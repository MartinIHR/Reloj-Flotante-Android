# Cronómetro Flotante para Android

Una sencilla aplicación de Android que implementa un cronómetro flotante que puede mostrarse sobre otras aplicaciones. Permite iniciar, pausar, reiniciar y cerrar el cronómetro desde la superposición.

## Capturas de Pantalla (Opcional pero Recomendado)

<!-- Si tienes capturas de pantalla, puedes añadirlas aquí.
Puedes subirlas a la carpeta de tu proyecto (ej. en una subcarpeta llamada `screenshots`)
y luego enlazarlas:
![Cronómetro Flotante en acción](screenshots/screenshot1.png)
![Notificación del cronómetro](screenshots/screenshot2.png)
-->

## Características Principales

*   **Cronómetro Flotante:** Un cronómetro que se superpone a otras aplicaciones.
*   **Controles Intuitivos:** Botones para Iniciar/Pausar, Reiniciar y Cerrar directamente en la superposición.
*   **Arrastrable:** La ventana del cronómetro se puede mover por la pantalla.
*   **Servicio en Primer Plano:** Utiliza un servicio en primer plano para asegurar que el cronómetro siga funcionando incluso si la actividad principal de la app está cerrada.
*   **Notificación Persistente:** Muestra una notificación mientras el servicio está activo, con una acción para detener el servicio.
*   **Solicitud de Permisos:** Maneja la solicitud del permiso `SYSTEM_ALERT_WINDOW` (Mostrar sobre otras aplicaciones) necesario para la superposición.
*   **Compatibilidad con Android Moderno:** Desarrollado pensando en las últimas versiones de Android (manejo de tipos de servicio en primer plano para Android 14+).

## Requisitos Previos

*   Android Studio (versión recomendada: [Indica la versión que usaste, ej. Iguana | 2023.2.1] o superior)
*   Dispositivo o Emulador Android con API nivel 23 (Android 6.0 Marshmallow) o superior.
    *   Para la funcionalidad completa de tipos de servicio en primer plano, se requiere API nivel 34 (Android 14) o superior para la prueba de esa característica específica.

## Cómo Configurar y Ejecutar el Proyecto

1.  **Clonar el Repositorio:**
bash git clone https://github.com/MartinIHR/Reloj-Flotante-Android.git
2.  **Abrir en Android Studio:**
    *   Abre Android Studio.
    *   Selecciona "Open" (Abrir).
    *   Navega hasta el directorio donde clonaste el repositorio y selecciónalo.
    *   Espera a que Android Studio sincronice el proyecto y descargue las dependencias de Gradle.

3.  **Ejecutar la Aplicación:**
    *   Conecta un dispositivo Android o inicia un emulador.
    *   Haz clic en el botón "Run 'app'" (icono de reproducción verde) en Android Studio.

4.  **Uso:**
    *   Al abrir la aplicación, verás botones para "Iniciar Cronómetro Flotante" y "Detener Cronómetro Flotante".
    *   Al presionar "Iniciar...", si es la primera vez, se te pedirá que concedas el permiso para "Mostrar sobre otras aplicaciones". Concede el permiso.
    *   El cronómetro flotante aparecerá en la pantalla.
    *   Puedes usar los botones en el cronómetro para controlar el tiempo o cerrarlo.
    *   También puedes detener el servicio desde la notificación o desde el botón "Detener..." en la app principal.

## Tecnologías y Librerías Utilizadas

*   Kotlin
*   Android SDK
*   Servicios en Primer Plano (Foreground Services)
*   WindowManager para superposiciones
*   Notificaciones de Android
*   Permisos en tiempo de ejecución (Runtime Permissions)
*   Material Components (para el tema base, si aplica)