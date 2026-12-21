
package com.company.util;

import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import nu.pattern.OpenCV;

import java.io.File;

public class ImagePreprocess {

    static {
        OpenCV.loadLocally();
    }

    public static String process(String path) {

        Mat image = new Mat();
        Mat gray = new Mat();
        Mat resized = new Mat();
        Mat denoise = new Mat();

        try {

            // 1. Baca gambar
            image = Imgcodecs.imread(path);

            if (image.empty()) {
                throw new RuntimeException(
                        "Gambar tidak terbaca: " + path
                );
            }

            // 2. Grayscale
            Imgproc.cvtColor(
                    image,
                    gray,
                    Imgproc.COLOR_BGR2GRAY
            );

            // 3. Resize 3x
            Imgproc.resize(
                    gray,
                    resized,
                    new Size(
                            gray.width() * 3,
                            gray.height() * 3
                    ),
                    0,
                    0,
                    Imgproc.INTER_CUBIC
            );

            // 4. Gaussian Blur ringan
            Imgproc.GaussianBlur(
                    resized,
                    denoise,
                    new Size(3, 3),
                    0
            );

            // 5. Simpan hasil preprocessing
            String fileName = "processed_"
                    + System.nanoTime()
                    + ".png";

            String output = new File(
                    System.getProperty("java.io.tmpdir"),
                    fileName
            ).getAbsolutePath();

            boolean saved = Imgcodecs.imwrite(
                    output,
                    denoise
            );

            if (!saved) {
                throw new RuntimeException(
                        "Gagal menyimpan hasil preprocessing"
                );
            }

            return output;

        } finally {

            // 6. Bebaskan memori OpenCV
            image.release();
            gray.release();
            resized.release();
            denoise.release();
        }
    }
}
