package com.heartfailure;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "heartfailure.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_PERFIL = "perfil_usuario";
    public static final String COL_UID = "uid";
    public static final String COL_NOMBRE = "nombre";
    public static final String COL_EMAIL = "email";
    public static final String COL_ROL = "rol";
    public static final String COL_SENSOR_ID = "sensor_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_PERFIL + " (" +
                COL_UID + " TEXT PRIMARY KEY, " +
                COL_NOMBRE + " TEXT, " +
                COL_EMAIL + " TEXT, " +
                COL_ROL + " TEXT, " +
                COL_SENSOR_ID + " TEXT)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PERFIL);
        onCreate(db);
    }

    public void guardarPerfilLocal(String uid, String nombre, String email, String rol, String sensorId) {
        SQLiteDatabase db = this.getWritableDatabase();
        // Limpa perfil anterior para manter sempre apenas o usuário ativo
        db.delete(TABLE_PERFIL, null, null);

        ContentValues values = new ContentValues();
        values.put(COL_UID, uid);
        values.put(COL_NOMBRE, nombre);
        values.put(COL_EMAIL, email);
        values.put(COL_ROL, rol);
        values.put(COL_SENSOR_ID, sensorId);

        db.insert(TABLE_PERFIL, null, values);
        db.close();
    }

    public void limpiarPerfilLocal() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_PERFIL, null, null);
        db.close();
    }
}