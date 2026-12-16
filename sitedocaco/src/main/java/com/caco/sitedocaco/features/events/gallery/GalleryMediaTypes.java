package com.caco.sitedocaco.features.events.gallery;

/** Content-Type dos arquivos que a galeria produz, pela extensão da chave. */
final class GalleryMediaTypes {

    private GalleryMediaTypes() {
    }

    static String of(String key) {
        return switch (key.substring(key.lastIndexOf('.') + 1)) {
            case "jpg" -> "image/jpeg";
            case "png" -> "image/png";
            case "mp4" -> "video/mp4";
            default -> "application/octet-stream";
        };
    }
}
