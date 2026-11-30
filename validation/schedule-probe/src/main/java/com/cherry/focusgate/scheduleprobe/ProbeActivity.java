package com.cherry.focusgate.scheduleprobe;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

/** An inert foreground app; contains no accounts, network access or user data. */
public final class ProbeActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TextView label = new TextView(this);
        label.setText("FocusGate · prueba de horario\nEsta app sólo comprueba el bloqueo.");
        label.setTextSize(24);
        label.setGravity(android.view.Gravity.CENTER);
        setContentView(label);
    }
}
