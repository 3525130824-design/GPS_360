package mx.edu.uth.mihelloapp.ws;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import mx.edu.uth.mihelloapp.TrayectoActivity;
import mx.edu.uth.mihelloapp.dto.Respuesta;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;


public class CapturaService extends Service {

    // Nombres de los datos que la Activity manda con el Intent
    public static final String EXTRA_USUARIO = "USUARIO";
    public static final String EXTRA_TRAYECTO = "TRAYECTO";

    private static final String CANAL_ID = "canal_captura";
    private static final int NOTIFICACION_ID = 2;
    private static final long INTERVALO_MS = 10000L;

    // --- Para ver la ruta en vivo en la pantalla (si está abierta) ---
    public interface Escucha {
        void alRecibirCoordenada(double latitud, double longitud, int puntosEnviados);
    }

    // La Activity se pone aquí en onResume y se quita en onPause
    public static Escucha escucha;
    // Todas las coordenadas del trayecto actual (para redibujar la ruta al volver a la pantalla)
    public static final java.util.ArrayList<double[]> coordenadas = new java.util.ArrayList<>();
    public static int puntosTotales = 0;
    // Para que la pantalla sepa si hay una captura en curso al volver a abrirse
    public static boolean activo = false;
    public static String trayectoActual = "";

    private NotificationManager manager;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationCallback locationCallback;
    private boolean escuchando = false;

    private String usuario = "invitado";
    private String trayecto = "";
    private int puntosEnviados = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        manager = getSystemService(NotificationManager.class);
        crearCanal();
        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);

        // Se ejecuta cada vez que llega una coordenada nueva (cada ~10 s)
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location ubicacion = locationResult.getLastLocation();
                if (ubicacion != null) {
                    enviarCoordenada(ubicacion.getLatitude(), ubicacion.getLongitude());
                }
            }
        };
    }

    @SuppressLint("MissingPermission") // la Activity ya pidió el permiso antes de iniciar el servicio
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // Usuario y trayecto llegan por Intent Extras
        String u = intent.getStringExtra(EXTRA_USUARIO);
        if (u != null) {
            usuario = u;
        }
        String t = intent.getStringExtra(EXTRA_TRAYECTO);
        if (t != null) {
            trayecto = t;
        }
        puntosEnviados = 0;
        activo = true;
        trayectoActual = trayecto;
        puntosTotales = 0;
        coordenadas.clear();

        // Convierte el servicio en "primer plano" mostrando la notificación
        startForeground(NOTIFICACION_ID, crearNotificacion(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);

        // Si se presiona Iniciar dos veces, primero quita la escucha anterior
        if (escuchando) {
            clienteUbicacion.removeLocationUpdates(locationCallback);
        }

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();
        clienteUbicacion.requestLocationUpdates(request, locationCallback,
                Looper.getMainLooper());
        escuchando = true;

        return START_REDELIVER_INTENT; // si Android lo cierra, lo reinicia con los mismos extras
    }

    @Override
    public void onDestroy() {
        clienteUbicacion.removeLocationUpdates(locationCallback); // deja de pedir GPS
        escuchando = false;
        activo = false;
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void enviarCoordenada(double latitud, double longitud) {
        coordenadas.add(new double[]{latitud, longitud});
        if (escucha != null) {
            escucha.alRecibirCoordenada(latitud, longitud, puntosEnviados);
        }

        RetrofitClient.getApi()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<Respuesta>() {
                    @Override
                    public void onResponse(@NonNull Call<Respuesta> call,
                                           @NonNull Response<Respuesta> response) {
                        Respuesta body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            puntosTotales = puntosEnviados;
                            if (escucha != null) {
                                escucha.alRecibirCoordenada(latitud, longitud, puntosEnviados);
                            }
                            manager.notify(NOTIFICACION_ID, crearNotificacion());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Respuesta> call, @NonNull Throwable t) {
                        // Sin conexión: se reintenta con la siguiente coordenada
                    }
                });
    }

    private void crearCanal() {
        NotificationChannel canal = new NotificationChannel(
                CANAL_ID, "Captura de trayecto", NotificationManager.IMPORTANCE_LOW);
        canal.setDescription("Muestra el trayecto que se está capturando");
        manager.createNotificationChannel(canal);
    }

    private Notification crearNotificacion() {
        // Al tocar la notificación, se abre la pantalla de captura
        Intent abrir = new Intent(this, TrayectoActivity.class);
        abrir.putExtra(EXTRA_USUARIO, usuario);
        abrir.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendiente = PendingIntent.getActivity(
                this, 0, abrir, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Trayecto: " + trayecto)
                .setContentText("Puntos enviados: " + puntosEnviados)
                .setContentIntent(pendiente)
                .setOngoing(true)       // no se puede deslizar para quitarla
                .setOnlyAlertOnce(true) // no suena cada vez que se actualiza
                .build();
    }
}
