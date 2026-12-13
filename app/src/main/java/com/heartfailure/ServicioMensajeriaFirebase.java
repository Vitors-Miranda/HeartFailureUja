package com.heartfailure;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Servicio de mensajería Firebase (FCM) y utilidad centralizada para notificaciones locales.
 */
public class ServicioMensajeriaFirebase extends FirebaseMessagingService {

    public static final String ID_CANAL = "canal_alertas_medicas";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage mensajeRemoto) {
        super.onMessageReceived(mensajeRemoto);

        String titulo = "¡Alerta médica!";
        String cuerpo = "Se ha detectado una anomalía en el paciente.";

        if (mensajeRemoto.getNotification() != null) {
            if (mensajeRemoto.getNotification().getTitle() != null) {
                titulo = mensajeRemoto.getNotification().getTitle();
            }
            if (mensajeRemoto.getNotification().getBody() != null) {
                cuerpo = mensajeRemoto.getNotification().getBody();
            }
        } else if (!mensajeRemoto.getData().isEmpty()) {
            if (mensajeRemoto.getData().containsKey("titulo")) {
                titulo = mensajeRemoto.getData().get("titulo");
            }
            if (mensajeRemoto.getData().containsKey("cuerpo")) {
                cuerpo = mensajeRemoto.getData().get("cuerpo");
            }
        }

        mostrarNotificacion(this, titulo, cuerpo);
    }

    public static void mostrarNotificacion(Context contexto, String titulo, String cuerpo) {
        NotificationManager gestorNotificaciones =
                (NotificationManager) contexto.getSystemService(Context.NOTIFICATION_SERVICE);
        if (gestorNotificaciones == null) {
            return;
        }

        // Crear canal obligatorio en Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(
                    ID_CANAL,
                    "Alertas de pacientes",
                    NotificationManager.IMPORTANCE_HIGH
            );
            canal.setDescription("Notificaciones urgentes cuando un paciente presenta anomalías");
            gestorNotificaciones.createNotificationChannel(canal);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Al tocar la notificación se abre la aplicación
        Intent intencion = new Intent(contexto, MainActivity.class);
        intencion.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent intencionPendiente = PendingIntent.getActivity(
                contexto,
                0,
                intencion,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder constructor = new NotificationCompat.Builder(contexto, ID_CANAL)
                .setSmallIcon(R.drawable.ic_alerta)
                .setContentTitle(titulo)
                .setContentText(cuerpo)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(cuerpo))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(intencionPendiente);

        gestorNotificaciones.notify((int) System.currentTimeMillis(), constructor.build());
    }
}
