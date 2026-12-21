import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;
import org.gradle.api.provider.ProviderFactory;

public record BuildIdentity(String version, String build, String commit) {
    public static BuildIdentity read(ProviderFactory providers, File root) throws IOException {
        // Workshop ships the original identity but has no Git history.
        if (!new File(root, ".git").exists()) {
            var values = new Properties();
            try (var in = Files.newInputStream(root.toPath().resolve("42/identity"))) {
                values.load(in);
            }
            return new BuildIdentity(values.getProperty("version"), values.getProperty("build"),
                values.getProperty("commit"));
        }
        var tag = git(providers, "tag", "--points-at", "HEAD").lines()
            .filter(name -> name.matches("\\d+\\.\\d+\\.\\d+")).findFirst();
        var commit = git(providers, "rev-parse", "HEAD");
        var dirty = !git(providers, "status", "--porcelain").isBlank();
        var version = dirty ? commit.substring(0, 8) + "-dirty" : tag.orElse(commit.substring(0, 8));
        return new BuildIdentity(version, git(providers, "rev-list", "--count", "HEAD"), commit);
    }

    private static String git(ProviderFactory providers, String... args) {
        return providers.exec(spec -> {
            spec.setExecutable("git");
            spec.args((Object[]) args);
        }).getStandardOutput().getAsText().get().strip();
    }
}
