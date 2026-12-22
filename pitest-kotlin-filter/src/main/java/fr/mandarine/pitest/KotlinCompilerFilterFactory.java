package fr.mandarine.pitest;

import org.pitest.mutationtest.build.InterceptorParameters;
import org.pitest.mutationtest.build.MutationInterceptor;
import org.pitest.mutationtest.build.MutationInterceptorFactory;
import org.pitest.plugin.Feature;

/**
 * Entry point of the plugin. PIT discovers it through the file in
 * META-INF/services (Java's standard ServiceLoader mechanism).
 */
public class KotlinCompilerFilterFactory implements MutationInterceptorFactory {

    @Override
    public MutationInterceptor createInterceptor(InterceptorParameters params) {
        return new KotlinCompilerFilter();
    }

    @Override
    public Feature provides() {
        return Feature.named("FKOTLINCOMPILER")
                .withDescription(description())
                .withOnByDefault(true);
    }

    @Override
    public String description() {
        return "Drops mutants of code written by the Kotlin compiler, not by us";
    }
}
