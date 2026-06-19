package team.syndicate.terraform.engine.git.manager.util;


import team.syndicate.terraform.engine.utils.Asserts;

import java.net.URI;

public final class GitUtils {

    private GitUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static ParsedGitUrl parseUrl(final String url, final String provider) {
        Asserts.notBlank(url, "git URL");
        Asserts.notBlank(provider, "provider");

        URI gitUri = URI.create(url);
        String path = gitUri.getPath();
        String[] splittedPath = path.split("/");
        if (splittedPath.length != 3) {
            throw new IllegalArgumentException("Malformed git URL: " + url);
        }

        String repoName = splittedPath[2];
        if (repoName.endsWith(".git")) {
            repoName = repoName.replaceAll("\\.git$", "");
        }

        return new ParsedGitUrl(gitUri.getScheme(), gitUri.getHost(), splittedPath[1], repoName);
    }
}
