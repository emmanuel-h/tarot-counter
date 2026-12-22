// A tiny plugin for PIT (the mutation-testing tool). Build tooling only: nothing in
// this module is ever packaged in the app. See docs/mutation-testing.md.
plugins {
    `java-library`
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

dependencies {
    // compileOnly: PIT is already on the classpath when it loads this plugin.
    compileOnly(libs.pitest.command.line)
    testImplementation(libs.pitest.command.line)
    testImplementation(libs.junit)
}
