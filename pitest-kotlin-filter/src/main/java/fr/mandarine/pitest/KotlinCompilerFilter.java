package fr.mandarine.pitest;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.pitest.bytecode.analysis.ClassTree;
import org.pitest.bytecode.analysis.MethodTree;
import org.pitest.mutationtest.build.InterceptorType;
import org.pitest.mutationtest.build.MutationInterceptor;
import org.pitest.mutationtest.engine.Mutater;
import org.pitest.mutationtest.engine.MutationDetails;

/**
 * Removes the mutants no unit test can (or should) kill, because the mutated
 * bytecode was added by the Kotlin compiler. Mutants of our own code are kept.
 *
 * Each rule is deliberately narrow: a rule that is too wide would hide real test gaps.
 */
class KotlinCompilerFilter implements MutationInterceptor {

    /** Safety checks inserted by the compiler; removing the call is invisible to tests. */
    private static final List<String> COMPILER_CHECKS = List.of(
            "kotlin/jvm/internal/Intrinsics::checkNotNull",
            "kotlin/ResultKt::throwOnFailure",
            "kotlin/collections/CollectionsKt::throwCountOverflow",
            "kotlin/collections/CollectionsKt::throwIndexOverflow");

    private static final Set<String> EMPTY_FACTORIES = Set.of("emptyList", "emptySet", "emptyMap");

    private ClassTree tree;
    private InlinedLines inlined;

    @Override
    public InterceptorType type() {
        return InterceptorType.FILTER;
    }

    /** Called by PIT before each class. */
    @Override
    public void begin(ClassTree clazz) {
        tree = clazz;
        inlined = InlinedLines.parse(clazz.rawNode().sourceDebug);
    }

    @Override
    public void end() {
        tree = null;
        inlined = null;
    }

    @Override
    public Collection<MutationDetails> intercept(Collection<MutationDetails> mutations, Mutater mutater) {
        return mutations.stream().filter(m -> !isCompilerGenerated(m)).collect(Collectors.toList());
    }

    private boolean isCompilerGenerated(MutationDetails m) {
        return isRemovedCompilerCheck(m)
                || tree.method(m.getId().getLocation())
                        .map(method -> isCoroutineMachinery(method, m)
                                || returnsSameEmptyValue(method, m)
                                || isInlinedLibraryCode(method, m))
                        .orElse(false);
    }

    /** Rule 1: "removed call to Intrinsics.checkNotNull…" and similar. */
    private static boolean isRemovedCompilerCheck(MutationDetails m) {
        return m.getMutator().endsWith("VoidMethodCallMutator")
                && COMPILER_CHECKS.stream().anyMatch(m.getDescription()::contains);
    }

    /**
     * Rule 2: the state machine a `suspend` lambda is compiled to. After each suspend
     * call the compiler adds `if (result == COROUTINE_SUSPENDED) return COROUTINE_SUSPENDED`,
     * and a lambda without a result ends with `return Unit`.
     */
    private static boolean isCoroutineMachinery(MethodTree method, MutationDetails m) {
        if (!method.rawNode().name.equals("invokeSuspend")) return false;
        AbstractInsnNode mutated = method.instruction(m.getInstructionIndex());
        AbstractInsnNode before = method.realInstructionBefore(m.getInstructionIndex());

        boolean comparesReferences =
                mutated.getOpcode() == Opcodes.IF_ACMPNE || mutated.getOpcode() == Opcodes.IF_ACMPEQ;
        boolean returns = mutated.getOpcode() == Opcodes.ARETURN;

        return (comparesReferences || returns) && loadsSuspendedMarker(method, before)
                || returns && loadsUnit(before);
    }

    /** True when `insn` reads the local variable holding COROUTINE_SUSPENDED. */
    private static boolean loadsSuspendedMarker(MethodTree method, AbstractInsnNode insn) {
        if (!(insn instanceof VarInsnNode load) || load.getOpcode() != Opcodes.ALOAD) return false;
        for (AbstractInsnNode i : method.instructions()) {
            if (i instanceof MethodInsnNode call
                    && call.name.equals("getCOROUTINE_SUSPENDED")
                    && nextReal(call) instanceof VarInsnNode store
                    && store.getOpcode() == Opcodes.ASTORE
                    && store.var == load.var) {
                return true;
            }
        }
        return false;
    }

    /** The next actual instruction; labels, frames and line markers have opcode -1. */
    private static AbstractInsnNode nextReal(AbstractInsnNode insn) {
        AbstractInsnNode next = insn.getNext();
        while (next != null && next.getOpcode() == -1) next = next.getNext();
        return next;
    }

    private static boolean loadsUnit(AbstractInsnNode insn) {
        return insn instanceof FieldInsnNode field
                && field.owner.equals("kotlin/Unit") && field.name.equals("INSTANCE");
    }

    /**
     * Rule 3: `return emptyList()` mutated to `return Collections.emptyList()`. Both are
     * equal, so nothing changes. PIT knows this for Java's factories, not for Kotlin's.
     *
     * In `if (x) other else emptyList()` both branches share one return instruction, so
     * mutating it does change the result: such a shared return is kept.
     */
    private static boolean returnsSameEmptyValue(MethodTree method, MutationDetails m) {
        return m.getMutator().endsWith("EmptyObjectReturnValsMutator")
                && method.realInstructionBefore(m.getInstructionIndex()) instanceof MethodInsnNode call
                && call.owner.startsWith("kotlin/collections/")
                && EMPTY_FACTORIES.contains(call.name)
                && !isJumpedToAfter(method, call);
    }

    /** True when another branch jumps in between `insn` and the next real instruction. */
    private static boolean isJumpedToAfter(MethodTree method, AbstractInsnNode insn) {
        for (AbstractInsnNode n = insn.getNext(); n != null && n.getOpcode() == -1; n = n.getNext()) {
            if (n instanceof LabelNode label
                    && method.instructions().stream()
                            .anyMatch(i -> i instanceof JumpInsnNode jump && jump.label == label)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rule 4: the body of an inlined library function (see {@link InlinedLines}).
     *
     * Exception: in `filter { it.won }` the library's `if` directly tests the result of
     * our lambda. Negating it is the same as negating our condition, so it is kept.
     */
    private boolean isInlinedLibraryCode(MethodTree method, MutationDetails m) {
        if (!inlined.isFromLibrary(m.getLineNumber())) return false;
        boolean testsOurLambda = method.instruction(m.getInstructionIndex()) instanceof JumpInsnNode
                && !inlined.isFromLibrary(lineOf(method.realInstructionBefore(m.getInstructionIndex())));
        return !testsOurLambda;
    }

    /** The line an instruction belongs to: the closest line marker before it. */
    private static int lineOf(AbstractInsnNode insn) {
        for (AbstractInsnNode n = insn; n != null; n = n.getPrevious()) {
            if (n instanceof LineNumberNode line) return line.line;
        }
        return 0;
    }
}
