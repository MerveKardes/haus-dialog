package de.mervekardes.backend.common.web;

import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Returns the requested static file if it exists; otherwise {@code index.html}.
 * Unknown {@code /api} paths and missing files (paths with a file extension) stay 404.
 */
class SpaFallbackResourceResolver extends PathResourceResolver {

    private static final String INDEX_HTML = "index.html";

    @Override
    protected Resource getResource(String resourcePath, Resource location) throws IOException {
        Resource resource = super.getResource(resourcePath, location);
        if (resource != null || isApiPath(resourcePath) || looksLikeFile(resourcePath)) {
            return resource;
        }
        return super.getResource(INDEX_HTML, location);
    }

    private static boolean isApiPath(String path) {
        return path.equals("api") || path.startsWith("api/");
    }

    private static boolean looksLikeFile(String path) {
        String lastSegment = path.substring(path.lastIndexOf('/') + 1);
        return lastSegment.contains(".");
    }
}
