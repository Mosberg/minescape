import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class GifFirstFrame {
    private GifFirstFrame() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected a tab-separated GIF conversion list.");
        }

        try (BufferedReader reader = Files.newBufferedReader(Path.of(args[0]), StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                int separator = line.indexOf('\t');
                if (separator <= 0 || separator == line.length() - 1) {
                    throw new IOException("Invalid conversion entry on line " + lineNumber + ".");
                }

                Path source = Path.of(line.substring(0, separator));
                Path target = Path.of(line.substring(separator + 1));
                BufferedImage image = ImageIO.read(source.toFile());
                if (image == null) {
                    throw new IOException("Could not decode GIF: " + source);
                }
                if (!ImageIO.write(image, "png", target.toFile())) {
                    throw new IOException("No PNG writer is available for " + target);
                }
            }
        }
    }
}
