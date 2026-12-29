package pl.planer.wear;

import android.graphics.*;
import androidx.wear.protolayout.*;
import androidx.wear.tiles.RequestBuilders;
import androidx.wear.tiles.TileBuilders;
import androidx.wear.tiles.TileService;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import java.nio.ByteBuffer;

/** Kafelek: szklanka i licznik; dotknięcie dodaje szklankę. */
public class WaterTile extends TileService {
  private static final int W = 144, H = 170;

  @Override protected ListenableFuture<TileBuilders.Tile> onTileRequest(RequestBuilders.TileRequest request) {
    if ("add".equals(request.getCurrentState().getLastClickableId())) Water.change(this, 1);
    int n = Water.count(this);

    LayoutElementBuilders.Column column = new LayoutElementBuilders.Column.Builder()
        .addContent(text(n + "/" + Water.GOAL + (n >= Water.GOAL ? " ✓" : ""), 24, 0xFFEAF1EF))
        .addContent(new LayoutElementBuilders.Image.Builder().setResourceId("glass")
            .setWidth(DimensionBuilders.dp(72)).setHeight(DimensionBuilders.dp(85)).build())
        .addContent(text("dotknij: +1", 12, 0xFFA3B5B4))
        .build();

    LayoutElementBuilders.Box box = new LayoutElementBuilders.Box.Builder()
        .setWidth(DimensionBuilders.expand()).setHeight(DimensionBuilders.expand())
        .setModifiers(new ModifiersBuilders.Modifiers.Builder()
            .setClickable(new ModifiersBuilders.Clickable.Builder().setId("add")
                .setOnClick(new ActionBuilders.LoadAction.Builder().build()).build())
            .build())
        .addContent(column)
        .build();

    return Futures.immediateFuture(new TileBuilders.Tile.Builder()
        .setResourcesVersion("w" + Math.min(n, Water.GOAL))
        .setFreshnessIntervalMillis(30 * 60 * 1000L)
        .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(box))
        .build());
  }

  private static LayoutElementBuilders.Text text(String s, float size, int color) {
    return new LayoutElementBuilders.Text.Builder().setText(s)
        .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
            .setSize(DimensionBuilders.sp(size)).setColor(ColorBuilders.argb(color)).build())
        .build();
  }

  @Override protected ListenableFuture<ResourceBuilders.Resources> onTileResourcesRequest(RequestBuilders.ResourcesRequest request) {
    Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.RGB_565);
    Canvas g = new Canvas(b);
    g.drawColor(Color.BLACK);
    Path glass = new Path();
    glass.moveTo(18, 8);
    glass.lineTo(126, 8);
    glass.lineTo(110, 162);
    glass.lineTo(34, 162);
    glass.close();
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    float level = Math.min(Water.count(this), Water.GOAL) / (float) Water.GOAL;
    g.save();
    g.clipPath(glass);
    p.setColor(0xFF6CC9F2);
    g.drawRect(0, 162 - level * 142, W, 162, p);
    g.restore();
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(5);
    p.setStrokeJoin(Paint.Join.ROUND);
    p.setColor(0xFFEAF1EF);
    g.drawPath(glass, p);
    ByteBuffer pixels = ByteBuffer.allocate(b.getByteCount());
    b.copyPixelsToBuffer(pixels);

    return Futures.immediateFuture(new ResourceBuilders.Resources.Builder()
        .setVersion(request.getVersion())
        .addIdToImageMapping("glass", new ResourceBuilders.ImageResource.Builder()
            .setInlineResource(new ResourceBuilders.InlineImageResource.Builder()
                .setData(pixels.array()).setWidthPx(W).setHeightPx(H)
                .setFormat(ResourceBuilders.IMAGE_FORMAT_RGB_565).build())
            .build())
        .build());
  }
}
