package io.jenkins.jenkinsfile.runner.bootstrap;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertArrayEquals;

public class ClassLoaderBuilderTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void keepsClasspathOrderWhenCollectingAndExcludingJars() throws Exception {
        File first = tmp.newFile("first jar.jar");
        File excluded = tmp.newFile("excluded.jar");
        File last = tmp.newFile("last.jar");
        ClassLoaderBuilder builder = new ClassLoaderBuilder(getClass().getClassLoader())
                .collectJars(first)
                .collectJars(excluded)
                .collectJars(last)
                .collectJars(first)
                .excludeJars(excluded);

        try (URLClassLoader loader = (URLClassLoader) builder.make()) {
            assertArrayEquals(new URI[] {first.toURI(), last.toURI()},
                    Arrays.stream(loader.getURLs()).map(URL::toExternalForm).map(URI::create).toArray(URI[]::new));
        }
    }
}
