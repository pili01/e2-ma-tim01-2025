package com.example.habittrackerrpg.models;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;

public class ZigZagDecoration extends RecyclerView.ItemDecoration {
    private final Paint paint;
    private final int levelCount;
    private final int inactiveColor;
    private final int activeColor;
    private final int currentLevel;

    public ZigZagDecoration(Context ctx, int levelCount, int currentLevel) {
        this.levelCount = levelCount;
        this.currentLevel = currentLevel;
        int strokePx = dpToPx(ctx, 2);
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokePx);
        paint.setStrokeCap(Paint.Cap.ROUND);

        activeColor = ContextCompat.getColor(ctx, R.color.connector_active);
        inactiveColor = ContextCompat.getColor(ctx, R.color.connector_inactive);
    }

    // mapiranje: levelIndex -> adapter position
    private int adapterPosForLevelIndex(int i) {
        return i * 2 + (i % 2 == 0 ? 0 : 1);
    }

    @Override
    public void onDrawOver(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        // za svaki vidljivi par nivoa pokušaj nacrtati liniju
        for (int i = 0; i < levelCount - 1; i++) {
            int p1 = adapterPosForLevelIndex(i);
            int p2 = adapterPosForLevelIndex(i + 1);

            RecyclerView.ViewHolder vh1 = parent.findViewHolderForAdapterPosition(p1);
            RecyclerView.ViewHolder vh2 = parent.findViewHolderForAdapterPosition(p2);

            if (vh1 == null || vh2 == null) continue;

            View child1 = vh1.itemView;
            View child2 = vh2.itemView;

            View circle1 = child1.findViewById(R.id.levelCircle);
            View circle2 = child2.findViewById(R.id.levelCircle);
            if (circle1 == null || circle2 == null) continue;

            float offset = dpToPx(parent.getContext(), 4); // 4dp ispod/iznad
            float c1y = child1.getTop() + circle1.getBottom() + offset * 3;
            float c2y = child2.getTop() + circle2.getTop() - offset;

            float c1x = child1.getLeft() + circle1.getLeft() + circle1.getWidth() * 0.5f;

            float c2x = child2.getLeft() + circle2.getLeft() + circle2.getWidth() * 0.5f;


            // crtamo pozadinsku (inactive) tanju liniju, pa aktivnu iznad (možeš prilagoditi)
            paint.setColor(inactiveColor);
            canvas.drawPath(makeStepPath(c1x, c1y, c2x, c2y), paint);

            if (i >= currentLevel - 1) continue; // samo do currentLevel - 1
            paint.setColor(activeColor);
            // malo tanji overlay active (može biti isti width)
            canvas.drawPath(makeStepPath(c1x, c1y, c2x, c2y), paint);
        }
    }

    // pravi L/step path: c1 -> vert to mid -> horiz to c2.x -> down to c2
    private Path makeStepPath(float x1, float y1, float x2, float y2) {
        Path path = new Path();
        float midY = (y1 + y2) / 2f;
        path.moveTo(x1, y1);
        path.lineTo(x1, midY);
        path.lineTo(x2, midY);
        path.lineTo(x2, y2);
        return path;
    }

    private static int dpToPx(Context ctx, int dp) {
        float density = ctx.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
