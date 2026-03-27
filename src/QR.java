import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.*;

public class QR extends Canvas {
    private BitMatrix bm;

    public void setContent(String url) {
        try {
            bm = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 280, 280);
            repaint();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void clear() { bm = null; repaint(); }

    public void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Color.WHITE); g.fillRect(0,0,w,h);
        if (bm == null) {
            g.setColor(new Color(180,180,200));
            g.setFont(new Font("SansSerif",Font.PLAIN,13));
            String s = "QR will appear here";
            g.drawString(s,(w-g.getFontMetrics().stringWidth(s))/2,h/2);
            return;
        }
        int sz = bm.getWidth();
        int cell = Math.min(w,h)/sz;
        int ox = (w-cell*sz)/2, oy = (h-cell*sz)/2;
        for (int x=0;x<sz;x++)
            for (int y=0;y<sz;y++) {
                g.setColor(bm.get(x,y)?Color.BLACK:Color.WHITE);
                g.fillRect(ox+x*cell, oy+y*cell, cell, cell);
            }
    }
}
