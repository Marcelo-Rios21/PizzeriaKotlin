# PizzeriaKotlin

Aplicación Android para la gestión básica de clientes, productos y pedidos de una pizzería.

Desarrollada en Kotlin con Jetpack Compose y una arquitectura modular MVVM mediante Gradle, aplicando los principios SOLID y KISS. La interfaz incorpora navegación interactiva, animaciones y notificaciones de progreso para mejorar la experiencia del usuario.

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
- StateFlow
- SavedStateHandle
- JUnit y AndroidX Core Testing
- Kotlin Coroutines Test
- Compose UI Testing y Espresso

## Arquitectura

El proyecto está organizado en tres módulos Gradle mediante una arquitectura MVVM (Model-View-ViewModel).

| Módulo | Responsabilidad |
| --- | --- |
| app | Interfaz, navegación y estados de presentación |
| datos | Entidades, reglas de negocio y repositorios |
| utilidades | Funciones generales reutilizables |

### app

Módulo principal de la aplicación Android.

Contiene los siguientes paquetes:

| Paquete | Contenido |
| --- | --- |
| view | NavegacionPizzeria, PantallaResumen, PantallaClientes, PantallaProductos, PantallaPedidos y ComponentesComunes |
| viewmodel | MainViewModel, RegistroViewModel, ConsultaViewModel y ProcesamientoPizzeria |
| di | PizzeriaViewModelFactory |
| ui.theme | Configuración visual de la aplicación |

MainActivity actúa como punto de entrada de la aplicación.

### datos

Módulo responsable de los modelos y la lógica de negocio.

| Paquete | Contenido |
| --- | --- |
| model | Usuario, Cliente, Producto, Pedido, Repartidor, Promocionable y ResumenPizzeria |
| local | RegistroPizzeria |
| repository | ResumenRepositorio, RegistroRepositorio, ProductoRepositorio y PizzeriaRepositorioLocal |

RegistroPizzeria administra las colecciones en memoria. Su acceso se encuentra encapsulado dentro del módulo.

Los repositorios proporcionan interfaces independientes para las operaciones de resumen, clientes, pedidos y productos.

### utilidades

Módulo que contiene funciones generales reutilizables.

Actualmente incluye la validación de precios utilizada por el modelo de productos.

### Dependencias entre módulos

La aplicación utiliza la siguiente relación:

    app -> datos -> utilidades

Los módulos están declarados en settings.gradle.kts y sus dependencias se configuran mediante Gradle.

### Model-View-ViewModel

| Componente | Responsabilidad |
| --- | --- |
| Model | Entidades, validaciones, reglas de negocio y almacenamiento |
| View | Presentación de estados e interacciones mediante Jetpack Compose |
| MainViewModel | Carga inicial y actualización del resumen |
| RegistroViewModel | Formulario de clientes y registro de pedidos |
| ConsultaViewModel | Formulario y registro de productos |
| ProcesamientoPizzeria | Coordinación del progreso compartido |

PizzeriaViewModelFactory proporciona las dependencias mediante constructores y comparte una instancia del repositorio local entre los tres ViewModels.

Las vistas reciben estados y funciones de interacción, sin acceder directamente al almacenamiento.

El repositorio publica los cambios del resumen mediante StateFlow. MainViewModel los transforma en estados observables mediante LiveData.

    View -> ViewModel -> Repositorio -> Model

    Repositorio -> StateFlow -> ViewModel -> LiveData -> View

### Principios SOLID y KISS

| Principio | Aplicación |
| --- | --- |
| SRP | Separación de responsabilidades entre modelo, vistas y ViewModels |
| OCP | Interfaces que facilitan incorporar otras implementaciones de repositorio |
| LSP | Sustitución de repositorios por implementaciones compatibles durante las pruebas |
| ISP | Contratos independientes para resumen, registros y productos |
| DIP | ViewModels dependientes de interfaces e inyección por constructor |

KISS se aplica mediante componentes pequeños, una única Activity, repositorios sencillos, inyección de dependencias nativa y ausencia de capas o frameworks adicionales innecesarios.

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

El resumen se actualiza mediante StateFlow, MainViewModel y LiveData cuando cambian los registros.

La pantalla presenta exclusivamente información relacionada con los registros de la aplicación.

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

El estado de progreso se coordina mediante ProcesamientoPizzeria y se comparte entre los ViewModels utilizando LiveData y Kotlin Coroutines.

La carga inicial del resumen y la generación de pedidos se ejecutan de forma asíncrona mediante Dispatchers.Default.

El procesamiento mantiene una duración mínima de 800 milisegundos. El indicador utiliza animaciones de entrada y salida de 150 milisegundos.

Los botones de registro se deshabilitan temporalmente durante el procesamiento para evitar operaciones simultáneas.

Al finalizar la operación, tanto en caso de éxito como de error, el indicador desaparece y los botones vuelven a habilitarse.

### Formularios

Los formularios incluyen validaciones y mensajes de confirmación.

Después de registrar correctamente un cliente o producto, los campos se limpian automáticamente.

Si ocurre un error de validación, los campos conservan su contenido para permitir correcciones.

Los datos pendientes de los formularios se conservan mediante los ViewModels y SavedStateHandle.

Los mensajes de confirmación y error pertenecen a sus respectivas pantallas. La navegación descarta los mensajes anteriores, incluyendo las confirmaciones asíncronas obsoletas.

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

Las pruebas unitarias verifican el modelo, los repositorios y los estados de presentación de los ViewModels.

Las pruebas instrumentales verifican la integración entre la interfaz Compose, los ViewModels y el modelo en Android.

Para ejecutar las pruebas unitarias desde la terminal del proyecto:

    .\gradlew.bat :datos:testDebugUnitTest :app:testDebugUnitTest

Para compilar la aplicación:

    .\gradlew.bat :app:assembleDebug

Para ejecutar las pruebas instrumentales con un dispositivo conectado:

    .\gradlew.bat :app:connectedDebugAndroidTest

La gestión de los informes generados corresponde a Gradle. No es necesario eliminar manualmente los resultados anteriores.

### Resultados de pruebas unitarias

| Clase | Aprobadas |
| --- | ---: |
| PedidoTest | 4/4 |
| RegistroPizzeriaTest | 5/5 |
| ValidacionesModeloTest | 4/4 |
| PizzeriaRepositorioLocalTest | 8/8 |
| MainViewModelTest | 3/3 |
| RegistroViewModelTest | 9/9 |
| ConsultaViewModelTest | 6/6 |
| **Total** | **39/39** |

La ejecución finalizó en 9 segundos, sin fallos, errores ni pruebas omitidas.

Las pruebas de ViewModels utilizan repositorios simulados, ejecución síncrona de LiveData y tiempo virtual para verificar los estados y operaciones asíncronas.

### Resultados de pruebas instrumentales

| Dispositivo | Android | API | Aprobadas | Duración |
| --- | --- | ---: | ---: | ---: |
| Medium_Phone_API_37.0 | 17 | 37 | 8/8 | 76,84 s |
| Pixel_Tablet | 16 | 36 | 8/8 | 90,80 s |

Las pruebas incluyen dos comprobaciones existentes y seis pruebas de integración MVVM:

- Inicio y navegación.
- Validaciones y aislamiento de errores.
- Registro completo y actualización reactiva.
- Conservación de formularios y limpieza de mensajes.
- Conservación de estados al recrear la Activity.
- Descarte de mensajes asíncronos obsoletos.

No se registraron fallos, errores ni pruebas omitidas en ambos dispositivos.

Una ejecución adicional de regresión en teléfono confirmó nuevamente las ocho pruebas aprobadas en 67,64 segundos.

Las duraciones corresponden al proceso completo de Gradle, incluyendo compilación y ejecución.

### Validación funcional

La aplicación fue validada manualmente en ambos dispositivos virtuales.

| Bloque | Teléfono |
| --- | ---: |
| Inicio y navegación | 6/6 |
| Validaciones y aislamiento de mensajes | 5/5 |
| Registro de clientes y productos | 5/5 |
| Pedidos y comunicación reactiva | 5/5 |
| Estado y ciclo de vida | 3/3 |
| **Total** | **24/24** |

En tablet se realizaron ocho comprobaciones adicionales de funcionamiento, distribución visual, navegación, formularios, progreso y cambios de orientación.

Las ocho comprobaciones fueron aprobadas.

### Resumen de validación

Resultados del 7 de diciembre de 2026:

| Validación | Aprobadas |
| --- | ---: |
| Pruebas unitarias | 39/39 |
| Pruebas instrumentales en teléfono | 8/8 |
| Pruebas instrumentales en tablet | 8/8 |
| Comprobaciones manuales en teléfono | 24/24 |
| Comprobaciones manuales en tablet | 8/8 |
| **Total del ciclo principal** | **87/87** |

El proyecto contiene 47 pruebas automatizadas distintas: 39 unitarias y 8 instrumentales.

El total del ciclo principal no incluye la ejecución adicional de regresión.

## Incidencias y mejoras

| ID | Incidencia | Solución aplicada |
| --- | --- | --- |
| INC-01 | Ruta con caracteres no ASCII | Renombrar la carpeta utilizando caracteres ASCII |
| INC-02 | Prueba dependiente de la promoción de diciembre | Utilizar fechas explícitas en las pruebas |
| INC-03 | Configuración local del SDK ausente | Sincronizar Android Studio y generar local.properties |
| INC-04 | Validaciones incompletas en entidades | Centralizar las validaciones en Cliente y Producto |
| INC-05 | Conflicto de receptor en AnimatedVisibility | Encapsular la transición en un composable independiente |
| INC-06 | Importación incorrecta de assertDoesNotExist | Eliminar la importación innecesaria |
| INC-07 | Error al eliminar informes instrumentales | Delegar la gestión de informes a Gradle |

Todas las incidencias fueron resueltas y verificadas.

En INC-02 se obtuvo un total de 13566 frente a los 14280 esperados, debido a una promoción dependiente de la fecha. La prueba se corrigió sin modificar la regla de negocio.

En INC-07, la limpieza inicial mediante Robocopy no evitó la reaparición del problema. La solución operativa consistió en eliminar la limpieza manual y delegar la gestión de informes a Gradle. La longitud de las rutas de Windows fue una causa probable, no confirmada definitivamente.

También se corrigieron los mensajes fuera de contexto y se eliminó el código demostrativo que no pertenecía a los registros de la aplicación.

Estas mejoras fueron verificadas mediante pruebas unitarias, instrumentales y comprobaciones manuales.

## Evidencias

La carpeta evidencias contiene capturas del funcionamiento de la aplicación, su arquitectura y los resultados de las pruebas.

| Evidencia | Descripción |
| --- | --- |
| [Arquitectura modular](evidencias/arquitectura_modular.png) | Organización de los módulos Gradle |
| [Arquitectura MVVM](evidencias/arquitectura_MVVM.png) | Separación de los componentes |
| [Pruebas unitarias](evidencias/pruebas_unitarias.png) | Resultados de las 39 pruebas |
| [Pruebas en teléfono](evidencias/pruebas_telefono.png) | Validación instrumental en Android 17 |
| [Pruebas en tablet](evidencias/pruebas_tablet.png) | Validación instrumental en Android 16 |
| [Resumen inicial](evidencias/Resumen_inicial.png) | Pantalla principal sin registros |
| [Carga inicial](evidencias/carga_inicial.png) | Procesamiento inicial |
| [Menú interactivo](evidencias/Menu_interactivo.png) | Opciones de navegación e iconos |
| [Registro de cliente](evidencias/registro_cliente.png) | Confirmación y limpieza del formulario |

Las evidencias anteriores se conservan en el repositorio como referencia histórica.

## Almacenamiento

Los registros se mantienen en memoria durante la ejecución de la aplicación y se conservan durante los cambios de configuración mediante los ViewModels y el repositorio compartido.

No se utiliza una base de datos ni se implementa persistencia entre reinicios del proceso.

## Alcance

La aplicación proporciona una interfaz básica para gestionar clientes, productos y pedidos mediante una arquitectura modular MVVM.

No implementa un sistema CRUD completo ni funcionalidades avanzadas de administración.

La generación de pedidos utiliza automáticamente el último cliente y producto registrados. La selección independiente de clientes y productos todavía no está implementada.


## EFT-01 - Autenticacion y persistencia

### Infraestructura

- Firebase Authentication mediante correo y contrasena.
- Cloud Firestore con persistencia y sincronizacion entre dispositivos.
- Firebase BoM 34.7.0, compatible con Kotlin 2.2.10.
- Arquitectura MVVM y separacion de los modulos app, datos y utilidades.
- Repositorio Firebase para produccion y repositorio local para pruebas.
- Operaciones asincronas mediante corrutinas.

### Seguridad

- Perfiles PERSONAL y CLIENTE.
- Control de acceso en las Activities administrativas.
- Recuperacion de contrasena mediante correo electronico.
- Verificacion del perfil autorizado en Firestore.
- Reglas de seguridad disponibles en firestore.rules.
- Cache Firestore en memoria para los datos administrativos.

### Persistencia

Colecciones: usuarios, clientes, productos, pedidos, repartidores y contadores.

Los identificadores se generan mediante transacciones. Los pedidos
conservan una instantanea del cliente y de los productos registrados.

### Configuracion Firebase

1. Registrar la aplicacion com.example.pizzeriaapp.
2. Configurar google-services.json en el modulo app.
3. Habilitar Authentication mediante correo y contrasena.
4. Crear Cloud Firestore y publicar firestore.rules.
5. Crear las cuentas autorizadas en Authentication.
6. Crear un documento por UID en la coleccion usuarios,
   con los campos rol y activo.

No incluir contrasenas reales ni claves privadas en el repositorio.

### Validaciones

- 71 pruebas unitarias aprobadas.
- Pruebas instrumentales exitosas en telefono y tablet.
- Inicio de sesion, cierre de sesion y recuperacion validados.
- Persistencia comprobada tras reiniciar la aplicacion.
- Sincronizacion en tiempo real entre telefono y tablet comprobada.

