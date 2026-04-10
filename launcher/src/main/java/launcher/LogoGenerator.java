package launcher;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

public class LogoGenerator {

    public static BufferedImage createLogo(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,         RenderingHints.VALUE_RENDER_QUALITY);

        // Transparent bg
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, width, height);
        g.setComposite(AlphaComposite.SrcOver);

        int cx = width / 2;
        int cy = height / 2;

        // ── Gem / diamond shape ───────────────────────────────────────────────
        int gw = (int)(width * 0.82), gh = (int)(height * 0.88);
        int[] gx = { cx,        cx+gw/2,   cx+gw/2,  cx,       cx-gw/2,  cx-gw/2 };
        int[] gy = { cy-gh/2,   cy-gh/4,   cy+gh/4,  cy+gh/2,  cy+gh/4,  cy-gh/4 };
        Polygon gem = new Polygon(gx, gy, 6);

        // Outer glow rings
        for (int i = 18; i > 0; i--) {
            g.setColor(new Color(124, 58, 237, (int)(255 * 0.025 * i / 18.0)));
            g.setStroke(new BasicStroke(i * 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(gem);
        }

        // Gem fill
        GradientPaint fill = new GradientPaint(cx, cy - gh/2,
            new Color(0x1a0a2e), cx, cy + gh/2, new Color(0x080514));
        g.setPaint(fill); g.fill(gem);

        // Gem border gradient
        LinearGradientPaint border = new LinearGradientPaint(
            new Point2D.Float(cx - gw/2f, cy), new Point2D.Float(cx + gw/2f, cy),
            new float[]{0f, 0.5f, 1f},
            new Color[]{new Color(0x4f46e5), new Color(0xa78bfa), new Color(0x4f46e5)}
        );
        g.setPaint(border);
        g.setStroke(new BasicStroke(2.0f));
        g.draw(gem);

        // Top-left facet highlight
        int[] hx = {cx, cx + gw/2, cx};
        int[] hy = {cy - gh/2, cy - gh/4, cy - gh/8};
        g.setColor(new Color(255, 255, 255, 18)); g.fillPolygon(hx, hy, 3);

        // Inner gem lines (facets)
        g.setStroke(new BasicStroke(0.8f));
        g.setColor(new Color(167, 139, 250, 40));
        g.drawLine(cx, cy - gh/2, cx, cy + gh/2);
        g.drawLine(cx - gw/2, cy - gh/4, cx + gw/2, cy + gh/4);
        g.drawLine(cx - gw/2, cy + gh/4, cx + gw/2, cy - gh/4);

        // ── "ONYX" text ───────────────────────────────────────────────────────
        Font font = new Font("Arial", Font.BOLD, (int)(height * 0.42));
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String text = "ONYX";
        int tx = cx - fm.stringWidth(text) / 2;
        int ty = cy + fm.getAscent() / 3;

        GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), text);
        Shape textShape = gv.getOutline(tx, ty);

        // Text shadow
        g.setColor(new Color(0, 0, 0, 120));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(gv.getOutline(tx + 3, ty + 4));

        // Text glow
        for (int i = 10; i > 0; i--) {
            g.setColor(new Color(124, 58, 237, (int)(255 * 0.04 * i / 10.0)));
            g.setStroke(new BasicStroke(i * 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(textShape);
        }

        // Main text gradient: white top → purple bottom
        LinearGradientPaint textGrad = new LinearGradientPaint(
            new Point2D.Float(tx, ty - fm.getAscent()),
            new Point2D.Float(tx, ty),
            new float[]{0f, 0.45f, 1f},
            new Color[]{new Color(0xffffff), new Color(0xc4b5fd), new Color(0x7c3aed)}
        );
        g.setPaint(textGrad);
        g.fill(textShape);

        // Thin white outline
        g.setColor(new Color(255, 255, 255, 55));
        g.setStroke(new BasicStroke(1.0f));
        g.draw(textShape);

        // Shine on top half of letters
        Rectangle2D tb = textShape.getBounds2D();
        GradientPaint shine = new GradientPaint(
            0, (float)tb.getMinY(), new Color(255,255,255,60),
            0, (float)(tb.getMinY() + tb.getHeight()*0.4), new Color(255,255,255,0)
        );
        g.setPaint(shine); g.fill(textShape);

        // ── "CLIENT" subtitle ─────────────────────────────────────────────────
        Font subFont = new Font("Arial", Font.PLAIN, (int)(height * 0.11));
        g.setFont(subFont);
        FontMetrics sfm = g.getFontMetrics();
        String sub = "C L I E N T";
        int sx = cx - sfm.stringWidth(sub) / 2;
        int sy = ty + (int)(height * 0.14);

        // Subtitle glow
        g.setColor(new Color(124, 58, 237, 80));
        g.drawString(sub, sx + 1, sy + 1);

        // Subtitle gradient
        GradientPaint subGrad = new GradientPaint(
            sx, sy, new Color(0xa78bfa), sx + sfm.stringWidth(sub), sy, new Color(0x818cf8)
        );
        g.setPaint(subGrad);
        g.drawString(sub, sx, sy);

        // Decorative lines beside subtitle
        int lineY = sy - sfm.getAscent() / 2;
        int textEnd = sx + sfm.stringWidth(sub);
        int lineLen = sx - 20;

        GradientPaint ll = new GradientPaint(20, lineY, new Color(0x7c3aed, true), sx - 10, lineY, new Color(0x7c3aed));
        g.setPaint(ll); g.setStroke(new BasicStroke(1f));
        g.drawLine(20, lineY, sx - 10, lineY);

        GradientPaint rl = new GradientPaint(textEnd + 10, lineY, new Color(0x7c3aed), width - 20, lineY, new Color(0x7c3aed, true));
        g.setPaint(rl);
        g.drawLine(textEnd + 10, lineY, width - 20, lineY);

        g.dispose();
        return img;
    }

    /** Creates a square icon version (for window icon) */
    public static BufferedImage createIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, size, size);
        g.setComposite(AlphaComposite.SrcOver);

        int cx = size / 2, cy = size / 2;
        int r = (int)(size * 0.44);

        // Hexagon
        int[] hx = new int[6], hy = new int[6];
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(60 * i - 30);
            hx[i] = (int)(cx + r * Math.cos(angle));
            hy[i] = (int)(cy + r * Math.sin(angle));
        }
        Polygon hex = new Polygon(hx, hy, 6);

        // Glow
        for (int i = 10; i > 0; i--) {
            g.setColor(new Color(124, 58, 237, (int)(255 * 0.03 * i / 10.0)));
            g.setStroke(new BasicStroke(i * 2f));
            g.draw(hex);
        }

        // Fill
        GradientPaint fill = new GradientPaint(cx, cy - r, new Color(0x1a0a2e), cx, cy + r, new Color(0x080514));
        g.setPaint(fill); g.fill(hex);

        // Border
        LinearGradientPaint border = new LinearGradientPaint(
            new Point2D.Float(cx - r, cy), new Point2D.Float(cx + r, cy),
            new float[]{0f, 0.5f, 1f},
            new Color[]{new Color(0x4f46e5), new Color(0xa78bfa), new Color(0x4f46e5)}
        );
        g.setPaint(border); g.setStroke(new BasicStroke(2f)); g.draw(hex);

        // "O" letter in center
        Font font = new Font("Arial", Font.BOLD, (int)(size * 0.42));
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String letter = "O";
        int lx = cx - fm.stringWidth(letter) / 2;
        int ly = cy + fm.getAscent() / 3;

        GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), letter);
        Shape ls = gv.getOutline(lx, ly);

        // Glow
        for (int i = 6; i > 0; i--) {
            g.setColor(new Color(124, 58, 237, (int)(255 * 0.05 * i / 6.0)));
            g.setStroke(new BasicStroke(i * 2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(ls);
        }

        LinearGradientPaint tg = new LinearGradientPaint(
            new Point2D.Float(lx, ly - fm.getAscent()),
            new Point2D.Float(lx, ly),
            new float[]{0f, 1f},
            new Color[]{new Color(0xffffff), new Color(0x7c3aed)}
        );
        g.setPaint(tg); g.fill(ls);
        g.setColor(new Color(255,255,255,50)); g.setStroke(new BasicStroke(0.8f)); g.draw(ls);

        g.dispose();
        return img;
    }

    public static void saveToFile(BufferedImage img, Path path) throws Exception {
        java.nio.file.Files.createDirectories(path.getParent());
        ImageIO.write(img, "PNG", path.toFile());
    }
}
