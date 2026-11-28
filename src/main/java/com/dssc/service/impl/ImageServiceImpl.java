package com.dssc.service.impl;

import com.dssc.service.ImageService;
import javafx.scene.image.Image;

import java.io.File;

public class ImageServiceImpl implements ImageService {

    @Override
    public Image loadImage(String imagePath) {

        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }

        File imageFile = new File(imagePath);

        if (!imageFile.exists() || !imageFile.isFile()) {
            return null;
        }

        try {

            Image image = new Image(
                    imageFile.toURI().toString(),
                    false
            );

            if (image.isError()) {
                return null;
            }

            return image;

        } catch (Exception e) {

            System.err.println(
                    "Failed to load image: " + imagePath
            );

            return null;
        }
    }
}