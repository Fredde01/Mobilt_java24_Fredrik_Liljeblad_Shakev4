package com.example.uppgift1;

// Importer
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;
import androidx.appcompat.app.AppCompatActivity;

// MainActivity implementerar SensorEventListener för att kunna lyssna på sensordata
public class MainActivity extends AppCompatActivity implements SensorEventListener {

    // Sensorhantering
    private SensorManager sensorManager;
    private Sensor accelerometer, gyroscope;

    // UI-komponenter för att visa data
    private ProgressBar progressX, progressY, progressZ;
    private TextView titleTextview, textX, textY, textZ;
    private ImageView imageX, imageY, imageZ;
    private ToggleButton toggleButton;
    private Switch switchSensor;

    // Gränsvärde för att upptäcka skakningar
    private static final float SHAKE_THRESHOLD = 3.0f;
    private long lastShakeTime = 0; // För att inte visa varning för ofta

    // Flagga för att avgöra vilken sensor som används
    private boolean isUsingGyroscope = false;
    private boolean isSensorOn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Sätter layouten från XML

        // Initiera sensorer
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

        // Hämta referenser till progress bars
        progressX = findViewById(R.id.progressBarX);
        progressY = findViewById(R.id.progressBarY);
        progressZ = findViewById(R.id.progressBarZ);

        // Hämta referenser till text views
        titleTextview = findViewById(R.id.titleTextview);
        textX = findViewById(R.id.textX);
        textY = findViewById(R.id.textY);
        textZ = findViewById(R.id.textZ);

        // Hämta referenser till bilder
        imageX = findViewById(R.id.imageX);
        imageY = findViewById(R.id.imageY);
        imageZ = findViewById(R.id.imageZ);

        // Hämta knappar
        toggleButton = findViewById(R.id.toggleButton);
        switchSensor = findViewById(R.id.switchSensor);

        // Sätt maxvärde för progress bars
        int maxValue = 20;
        progressX.setMax(maxValue);
        progressY.setMax(maxValue);
        progressZ.setMax(maxValue);

        // Lyssna på Toggle-knappen (aktivera/inaktivera sensor)
        toggleButton.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isSensorOn = isChecked;
            if (isChecked) {
                registerSelectedSensor(); // Registrera vald sensor
            } else {
                sensorManager.unregisterListener(this); // Stoppa sensorer
            }
        });

        // Lyssna på Switch (växla mellan accelerometer och gyroskop)
        switchSensor.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isUsingGyroscope = isChecked;

            // Uppdatera rubrik baserat på vald sensor
            titleTextview.setText(isChecked ? "Gyroscope(rad/s):" : "Accelerometer(m/s2)");

            // Om sensorn redan är på, uppdatera den valda sensorn
            if (isSensorOn) {
                sensorManager.unregisterListener(this);
                registerSelectedSensor();
            }
        });
    }

    // Registrerar vald sensor (accelerometer eller gyroskop)
    private void registerSelectedSensor() {
        Sensor sensor = isUsingGyroscope ? gyroscope : accelerometer;
        if (sensor != null) {
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    // Visar en varning (toast) om skakning upptäcks
    private void showEarthquakeWarning() {
        runOnUiThread(() -> {
            Toast.makeText(this, "Warning! Earthquake detected!", Toast.LENGTH_LONG).show();
        });
    }

    // Kallas varje gång sensordata uppdateras
    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        // Uppdatera användargränssnittet med nya värden
        updateUI(x, y, z);

        // Om accelerometer används, kontrollera om skakning sker
        if (!isUsingGyroscope && event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            double acceleration = Math.sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH;

            Log.d("ShakeDetection", "Acceleration: " + acceleration);

            if (acceleration > SHAKE_THRESHOLD) {
                long currentTime = System.currentTimeMillis();
                // Kontrollera att minst 2 sekunder passerat sedan senaste varning
                if (currentTime - lastShakeTime > 2000) {
                    lastShakeTime = currentTime;
                    showEarthquakeWarning(); // Visa varning
                }
            }
        }
    }

    // Kallas när sensorernas noggrannhet ändras (används inte här)
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    // Uppdaterar progressbars, text och färger baserat på sensorvärden
    private void updateUI(float x, float y, float z) {
        // Begränsa värdena så de inte överskrider maxvärdet
        int scaleX = Math.min(progressX.getMax(), (int) Math.abs(x));
        int scaleY = Math.min(progressY.getMax(), (int) Math.abs(y));
        int scaleZ = Math.min(progressZ.getMax(), (int) Math.abs(z));

        progressX.setProgress(scaleX);
        progressY.setProgress(scaleY);
        progressZ.setProgress(scaleZ);

        // Visa värden som text i formatet:
        textX.setText(String.format("X: %.2f", x));
        textY.setText(String.format("Y: %.2f", y));
        textZ.setText(String.format("Z: %.2f", z));

        // Ändra färg på bilder baserat på värde
        imageX.setColorFilter(getColorForValue(x));
        imageY.setColorFilter(getColorForValue(y));
        imageZ.setColorFilter(getColorForValue(z));
    }

    // Returnerar färg baserat på hur stort värdet är
    private int getColorForValue(float value) {
        float abs = Math.abs(value);
        if (abs < 2) return Color.GREEN;      // Litet värde – grönt
        else if (abs < 5) return Color.YELLOW; // Mellan – gult
        else return Color.RED;                // Högt värde – rött
    }

    // När aktiviteten pausas (t.ex. vid byte av app), stoppa sensorer
    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }
}
