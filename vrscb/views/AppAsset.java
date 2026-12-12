package vrscb.views;

import java.io.File;

final class AppAsset {
    private AppAsset() {
    }

    static File resolve(String relativePath) {
        String normalizedPath = relativePath.replace('/', File.separatorChar).replace('\\', File.separatorChar);
        File userDirectory = new File(System.getProperty("user.dir"));

        File[] candidates = {
            new File(userDirectory, normalizedPath),
            new File(userDirectory, "vrscb" + File.separatorChar + normalizedPath)
        };

        for (File candidate : candidates) {
            if (candidate.isFile()) {
                return candidate;
            }
        }

        return candidates[0];
    }
}
