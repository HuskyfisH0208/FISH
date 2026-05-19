import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;

// 主程式與圖形介面 (符合簡報提到的 Clean Java Swing GUI)
public class CartoonApp extends JFrame {
    private JLabel imageLabel;
    private BufferedImage originalImage;
    private BufferedImage processedImage;

    public CartoonApp() {
        setTitle("傳統卡通濾鏡 App (Java OOP)");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        imageLabel = new JLabel("請載入圖片", SwingConstants.CENTER);
        add(new JScrollPane(imageLabel), BorderLayout.CENTER);

        JPanel controlPanel = new JPanel();
        JButton loadBtn = new JButton("載入圖片");
        JButton processBtn = new JButton("套用卡通濾鏡");
        JButton saveBtn = new JButton("儲存圖片");

        loadBtn.addActionListener(e -> loadImage());
        processBtn.addActionListener(e -> applyFilter());
        saveBtn.addActionListener(e -> saveImage());

        controlPanel.add(loadBtn);
        controlPanel.add(processBtn);
        controlPanel.add(saveBtn);
        add(controlPanel, BorderLayout.SOUTH);
    }

    private void loadImage() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                originalImage = ImageIO.read(chooser.getSelectedFile());
                displayImage(originalImage);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "圖片載入失敗！");
            }
        }
    }

    private void applyFilter() {
        if (originalImage == null) return;
        
        // 實例化各個處理模組 (符合物件導向架構)
        CartoonProcessor processor = new CartoonProcessor();
        processedImage = processor.processToCartoon(originalImage);
        displayImage(processedImage);
    }

    private void saveImage() {
        if (processedImage == null) return;
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File output = new File(chooser.getSelectedFile().getAbsolutePath() + ".jpg");
                ImageIO.write(processedImage, "jpg", output);
                JOptionPane.showMessageDialog(this, "儲存成功！");
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private void displayImage(BufferedImage img) {
        // 縮放圖片以符合視窗預覽
        Image scaledImg = img.getScaledInstance(-1, 500, Image.SCALE_SMOOTH);
        imageLabel.setIcon(new ImageIcon(scaledImg));
        imageLabel.setText("");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CartoonApp().setVisible(true));
    }
}

// 核心處理模組：將所有影像處理邏輯封裝在此
class CartoonProcessor {
    
    public BufferedImage processToCartoon(BufferedImage src) {
        int width = src.getWidth();
        int height = src.getHeight();

        // 1. 色彩量化 (Color Quantization) - 減少顏色層次，產生平塗色塊感
        BufferedImage quantized = quantizeColors(src, 4); // 數值越小色塊感越重

        // 2. 邊緣偵測 (Sobel Edge Extraction) - 擷取黑色線條
        BufferedImage edges = detectEdgesSobel(src);

        // 3. 卡通渲染 (Cartoon Renderer) - 將黑線疊加到色塊圖上
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int edgeColor = edges.getRGB(x, y) & 0xFF; // 取得灰階值
                if (edgeColor < 100) { // 如果是黑色邊緣 (閾值設定)
                    result.setRGB(x, y, 0xFF000000); // 畫上黑線
                } else {
                    result.setRGB(x, y, quantized.getRGB(x, y)); // 填入量化後的顏色
                }
            }
        }
        return result;
    }

    // 色彩量化演算法 (簡化版：Posterization)
    private BufferedImage quantizeColors(BufferedImage src, int levels) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        int factor = 255 / (levels - 1);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                Color c = new Color(src.getRGB(x, y));
                int r = (c.getRed() / factor) * factor;
                int g = (c.getGreen() / factor) * factor;
                int b = (c.getBlue() / factor) * factor;
                out.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return out;
    }

    // Sobel 邊緣偵測演算法
    private BufferedImage detectEdgesSobel(BufferedImage src) {
        int width = src.getWidth();
        int height = src.getHeight();
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        
        // 灰階化
        int[][] gray = new int[width][height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(src.getRGB(x, y));
                gray[x][y] = (int)(c.getRed() * 0.299 + c.getGreen() * 0.587 + c.getBlue() * 0.114);
            }
        }

        // Sobel 矩陣運算
        int[][] gx = {{-1, 0, 1}, {-2, 0, 2}, {-1, 0, 1}};
        int[][] gy = {{-1, -2, -1}, {0, 0, 0}, {1, 2, 1}};

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int pixelX = 0, pixelY = 0;
                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        pixelX += gray[x + j][y + i] * gx[i + 1][j + 1];
                        pixelY += gray[x + j][y + i] * gy[i + 1][j + 1];
                    }
                }
                int magnitude = (int) Math.sqrt(pixelX * pixelX + pixelY * pixelY);
                int edgeValue = 255 - Math.min(255, magnitude); // 反轉顏色，讓邊緣變黑
                out.setRGB(x, y, new Color(edgeValue, edgeValue, edgeValue).getRGB());
            }
        }
        return out;
    }
}