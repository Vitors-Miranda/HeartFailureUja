<div align="center">
  <!-- Sustituye la ruta por la imagen oficial de tu universidad en tu repositorio (ej. docs/logo_uja.png) -->
  <img width="240" height="240" alt="image" src="https://github.com/user-attachments/assets/0f8810a7-bbfe-40df-b4ce-84831642e7ac" />

  <h1>Heart Failure</h1>
  <p><strong>Sistema móvil preventivo de monitorización cardíaca, análisis postural y alerta georreferenciada</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Platform Android" />
    <img src="https://img.shields.io/badge/Language-Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Language Java" />
    <img src="https://img.shields.io/badge/Architecture-MVC-191E1B?style=flat-square" alt="Architecture MVC" />
    <img src="https://img.shields.io/badge/Connectivity-BLE%20%2B%20GPS-0082FC?style=flat-square&logo=bluetooth&logoColor=white" alt="Connectivity BLE and GPS" />
    <img src="https://img.shields.io/badge/Local%20DB-SQLite-003B57?style=flat-square&logo=sqlite&logoColor=white" alt="Local DB SQLite" />
    <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?style=flat-square&logo=firebase&logoColor=black" alt="Backend Firebase" />
    <img src="https://img.shields.io/badge/UI%20Design-Figma-F24E1E?style=flat-square&logo=figma&logoColor=white" alt="UI Design Figma" />
  </p>
</div>

## Contexto Académico y Origen

Proyecto desarrollado para la asignatura **Servicios Móviles** del **Grado en Ingeniería Telemática** (Escuela Politécnica Superior de Linares, Universidad de Jaén) por **Vitor Samuel Miranda de Souza**.


## Diseño de Interfaces (Prototipo en Figma)

Antes de la implementación en Android Studio, se diseñó el flujo completo de pantallas y componentes visuales en **Figma**, estructurado en cinco vistas principales:

1. **Bienvenida y Selección de Perfil:** Identificación inicial del rol (*Soy paciente* o *Soy médico*) para adaptar el flujo de acceso.
2. **Autenticación y Registro:** Inicio de sesión y alta de cuentas vinculadas a Firebase Authentication y Cloud Firestore.
3. **Gestión de Dispositivo Asignado:** Estado de conexión BLE con el sensor preconfigurado por el especialista, estado de sincronización SQLite/Firestore y controles de simulación.
4. **Monitorización de Parámetros:** Visualización en tiempo real de frecuencia cardíaca (BPM), trazados ECG/PPG, nivel de actividad del acelerómetro y ángulo postural.
5. **Localización y Alerta:** Mapa georreferenciado con la última posición GPS registrada del paciente para asistencia rápida.

<div align="center">
  <!-- Guarda tu exportación de Figma en la carpeta docs/ (ej. docs/figma_pantallas.png) -->
  <img width="630" height="865" alt="image" src="https://github.com/user-attachments/assets/7543024c-8521-46a0-b2f2-fddb3227c712" />

  <p><em>Vista general del prototipo UI/UX diseñado en Figma.</em></p>
</div>


## Entorno de Pruebas y Alcance

Para validar el sistema cumpliendo con las especificaciones de la asignatura, se han establecido las siguientes premisas técnicas:

* **Emulación de Hardware:** En ausencia de sensores clínicos físicos, las tramas de datos biométricos se inyectan mediante un servidor GATT externo utilizando **nRF Connect for Mobile** o mediante un generador estocástico integrado en Java.
* **Detección Determinista Local:** La evaluación de riesgo se ejecuta íntegramente en el dispositivo móvil mediante umbrales condicionales, evitando latencias de red en situaciones críticas.
* **Sincronización Resiliente:** Si ocurre una incidencia sin cobertura de datos, el evento se registra en **SQLite** y se sincroniza automáticamente con **Cloud Firestore** al restablecerse la conectividad.
