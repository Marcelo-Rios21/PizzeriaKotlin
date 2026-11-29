# PizzeriaKotlin

Aplicación Android para la gestión básica de clientes, productos y pedidos de una pizzería.

Desarrollada en Kotlin con Jetpack Compose y una arquitectura modular mediante Gradle. La interfaz incorpora navegación interactiva, animaciones y notificaciones de progreso para mejorar la experiencia del usuario.

## Tecnologías

- Kotlin
- Android SDK
- Jetpack Compose
- Jetpack Compose Animation
- Material Design 3
- Android ViewModel
- LiveData
- Kotlin Coroutines
- Gradle
- Recursos vectoriales de Android

## Arquitectura

El proyecto está organizado en tres módulos independientes:

### app

Módulo principal de la aplicación Android.

Contiene:

- MainActivity
- NavegacionPizzeria
- PantallaResumen
- PantallaClientes
- PantallaProductos
- PantallaPedidos
- ResumenViewModel
- Interfaz de usuario con Jetpack Compose

La aplicación utiliza una única Activity y comparte una instancia de ResumenViewModel entre las diferentes pantallas.

### datos

Módulo responsable de los modelos y la lógica de negocio.

Contiene:

- Usuario
- Cliente
- Producto
- Pedido
- Repartidor
- Promocionable
- RegistroPizzeria

Incluye operaciones de registro, manejo de listas y cálculo de pedidos.

### utilidades

Módulo que contiene funciones generales reutilizables.

Actualmente incluye la validación de precios utilizada por el modelo de productos.

### Dependencias entre módulos

La aplicación utiliza la siguiente relación:

- app depende de datos.
- datos depende de utilidades.

Los módulos están declarados en settings.gradle.kts y sus dependencias se configuran mediante Gradle.

## Funcionalidades

### Gestión de clientes

Permite registrar clientes con:

- Nombre
- Dirección
- Teléfono
- Correo electrónico

### Gestión de productos

Permite registrar productos con nombre y precio.

La aplicación valida que el precio sea un valor numérico finito y no negativo.

### Gestión de pedidos

Permite registrar pedidos utilizando el último cliente y producto registrados.

La lógica de pedidos incluye:

- Cálculo de subtotales
- Descuentos por cantidad
- Promociones
- Cálculo de impuestos
- Total del pedido
- Cambio de estado
- Combinación de pedidos compatibles

### Resumen dinámico

La pantalla principal muestra:

- Número total de clientes registrados
- Número total de pedidos realizados
- Nombre del último cliente registrado

El resumen se actualiza mediante ViewModel y LiveData cuando cambian los registros.

También se conserva un cálculo demostrativo de un pedido, independiente de los registros realizados desde la interfaz.

### Navegación y menú interactivo

La aplicación dispone de una barra superior implementada mediante TopAppBar y un menú desplegable mediante DropdownMenu.

El menú permite acceder a cuatro pantallas:

- Inicio
- Clientes
- Productos
- Pedidos

Cada opción incorpora un ícono vectorial representativo.

La navegación conserva los registros realizados y permite regresar al inicio mediante el menú o la acción Atrás de Android.

### Animaciones

Las transiciones entre pantallas utilizan AnimatedVisibility de Jetpack Compose.

Se implementan las siguientes animaciones:

- Fade In de 350 milisegundos al mostrar una pantalla.
- Fade Out de 250 milisegundos al abandonar una pantalla.

La navegación utiliza MutableTransitionState para coordinar las transiciones y realizar el cambio de contenido cuando finaliza la animación de salida.

### Notificaciones de progreso

La aplicación utiliza CircularProgressIndicator para comunicar visualmente el estado de procesamiento.

Los mensajes de progreso incluyen:

- Cargando datos...
- Generando pedido...

El estado de progreso se gestiona mediante LiveData y Kotlin Coroutines desde ResumenViewModel.

La carga inicial del resumen y la generación de pedidos se ejecutan de forma asíncrona mediante Dispatchers.Default.

El indicador mantiene una duración visual mínima de 800 milisegundos para facilitar su percepción durante las operaciones en memoria.

Los botones de registro se deshabilitan temporalmente durante el procesamiento para evitar operaciones simultáneas.

Al finalizar la operación, tanto en caso de éxito como de error, el indicador desaparece y los botones vuelven a habilitarse.

### Formularios

Los formularios incluyen validaciones y mensajes de confirmación.

Después de registrar correctamente un cliente o producto, los campos se limpian automáticamente.

Si ocurre un error de validación, los campos conservan su contenido para permitir correcciones.

Los datos pendientes de los formularios también se conservan al navegar entre pantallas mediante rememberSaveable y rememberSaveableStateHolder.

## Requisitos

- Android Studio
- JDK 21 para Gradle
- Android SDK API 37
- SDK mínimo API 24
- Emulador Android o dispositivo físico compatible

## Ejecución

1. Abrir PizzeriaKotlin en Android Studio.
2. Verificar la configuración del Android SDK.
3. Sincronizar el proyecto con Gradle.
4. Seleccionar la configuración app.
5. Seleccionar un emulador o dispositivo físico.
6. Ejecutar la aplicación.

## Pruebas

El proyecto incluye pruebas unitarias e instrumentales.

Las pruebas unitarias verifican la lógica de pedidos, descuentos, promociones, registros y actualización del resumen.

Las pruebas instrumentales existentes verifican el funcionamiento de componentes del modelo en el entorno Android.

Para ejecutar las pruebas unitarias desde la terminal del proyecto:

    .\gradlew.bat :datos:testDebugUnitTest :app:testDebugUnitTest

Para compilar la aplicación:

    .\gradlew.bat :app:assembleDebug

Para ejecutar las pruebas instrumentales con un dispositivo conectado:

    .\gradlew.bat :app:connectedDebugAndroidTest

### Validación funcional

La aplicación fue validada manualmente en dos dispositivos virtuales:

- Medium Phone con Android API 37.
- Tablet Android en orientación horizontal.

Las comprobaciones funcionales incluyen:

| Prueba | Resultado |
| --- | --- |
| Inicio de la aplicación | Correcto |
| Menú desplegable e íconos | Correcto |
| Navegación entre pantallas | Correcto |
| Animaciones Fade In y Fade Out | Correcto |
| Conservación de formularios | Correcto |
| Registro de clientes y productos | Correcto |
| Generación de pedidos | Correcto |
| Indicadores de progreso | Correcto |
| Mensajes de confirmación y error | Correcto |
| Actualización del resumen | Correcto |
| Adaptación a teléfono y tablet | Correcto |

La compilación, las pruebas unitarias y las pruebas instrumentales en Medium Phone finalizaron satisfactoriamente.

## Evidencias

La carpeta evidencias contiene capturas y una grabación del funcionamiento de la aplicación.

| Evidencia | Descripción |
| --- | --- |
| [Estructura modular](evidencias/Estructura_modular.png) | Organización de los módulos Gradle. |
| [Resumen inicial](evidencias/Resumen_inicial.png) | Pantalla principal sin registros. |
| [Menú interactivo](evidencias/Menu_interactivo.png) | Menú desplegable con opciones e íconos. |
| [Indicador de progreso](evidencias/Progreso_pedido.png) | Notificación durante la generación de pedidos. |
| [Resumen dinámico](evidencias/Resumen_dinamico.png) | Actualización de los registros. |
| [Validación en tablet](evidencias/Validacion_tablet.png) | Funcionamiento en una pantalla de mayor tamaño. |
| [Video de animaciones](evidencias/Animaciones.mp4) | Transiciones Fade In y Fade Out durante la navegación. |

La grabación permite observar las transiciones en tiempo real, sin modificar las duraciones configuradas en el código.

## Almacenamiento

Los registros se mantienen en memoria durante la ejecución de la aplicación.

No se utiliza una base de datos ni se implementa persistencia entre reinicios del proceso.

## Alcance

La aplicación proporciona una interfaz básica para demostrar la integración entre los módulos, la lógica Kotlin y Jetpack Compose, incorporando navegación, animaciones y notificaciones de progreso.

No implementa un sistema CRUD completo ni funcionalidades avanzadas de administración.
