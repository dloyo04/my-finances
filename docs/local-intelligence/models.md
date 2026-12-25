# Modelos locales opcionales en Android

La aplicación funciona sin descargar ningún modelo. En **Ajustes → Inteligencia local**, el usuario puede consultar el origen y la licencia, descargar el archivo público o importar el mismo archivo `.litertlm` desde Archivos, y luego **Activar**. Descargar no activa automáticamente la inferencia. Desactivar deja los pesos instalados; Eliminar archivo libera el espacio y desactiva el modelo si correspondía. No se incorpora ningún peso al APK, a Git ni a las copias de seguridad.

| Modelo | Archivo exacto | Tamaño de descarga | Mínimo orientativo |
| --- | --- | ---: | --- |
| [Qwen 3.5 0.8B](https://huggingface.co/litert-community/Qwen3.5-0.8B/tree/912e9e56825d52994dd6b0ebdedffad7c0eaf129) | `Qwen3.5-0.8B_mixed48_h1024.litertlm` | 486.539.264 B (487 MB) | ARM64 y ~6 GB de RAM física |
| [Gemma 4 E2B](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/tree/c6a1202a829ddd234650c1adaebfa7215c935c8b) | `gemma-4-E2B-it.litertlm` | 2.481.831.936 B (2,48 GB) | ARM64 y ~8 GB de RAM física |

Los dos archivos concretos están fijados por revisión, tamaño y SHA-256 en ModelArtifact; se verifican por streaming y solo se publican mediante un reemplazo atómico. El espacio libre requerido añade 512 MiB de margen a cada archivo. No se instala nada si la comprobación falla; la cancelación elimina el archivo parcial. Si se termina el proceso durante una descarga, el archivo parcial se elimina en el siguiente arranque. La descarga necesita conexión, puede consumir datos y debe permanecer en la pantalla (preferible Wi-Fi); al salir se cancela. Se admite importar manualmente después de descargar el archivo por otro medio, sin que la aplicación obtenga credenciales ni acepte condiciones en nombre del usuario. Ambos repositorios etiquetan sus pesos Apache 2.0; consulta también la ficha del modelo base.

El adaptador está integrado con el motor [LiteRT-LM para Android 0.20.1](https://maven.google.com/web/index.html#com.google.ai.edge.litertlm:litertlm-android:0.20.1). Se eligió este runtime porque el Qwen mixto necesita al menos 0.20. El SDK está fijado, no usa latest.release. Se usa CPU como primera configuración, sin GPU/NPU ni dependencia de una nube. El coste del SDK nativo aumentará el APK; falta medirlo con un APK compilado. La presencia de archivo y RAM nominal no garantiza que todos los dispositivos lo ejecuten.

## Tratamiento de los datos

- La descarga realiza únicamente GET de los pesos públicos fijados; no envía texto financiero, identificadores, categorías, cuentas ni credenciales. La inferencia no hace peticiones de red.
- Solo se consulta el modelo elegido y únicamente para la extracción de una instrucción o una sugerencia de categoría. El resultado se valida de forma independiente y nunca dispone de un puerto de escritura de movimientos.
- Cada llamada inicia su propio Engine y una Conversation sin historial, herramientas ni razonamiento prolongado. Usa respuesta JSON restringida al esquema, muestreo codicioso y desactiva la decodificación especulativa (MTP) para no combinarla con restricciones, máximo de 4.096 tokens de contexto, 512 tokens de salida, límite de 45 segundos para generación (la inicialización nativa puede tardar adicionalmente) y cierre garantizado. El caché del SDK está separado por modelo; no se guarda texto ni historial por parte de NoMoney.
- Una operación ocupada, poca memoria disponible, ABI no admitida, error del runtime o salida inválida provoca abstención y deja activo el registro sin IA. Nunca se usa un servicio remoto de sustitución. La importación de estado de cuenta y sus validaciones siguen independientes.
- El historial de categorías se indexa por comercio, perfil y tipo de movimiento al cambiar los datos, no con cada tecla. Si hay coincidencias, no se inicia el modelo. Si no hay categorías válidas, tampoco se solicita una inferencia.
- El arranque frío es deliberado: libera RAM y evita reutilizar estado de conversaciones entre perfiles. La latencia, memoria real y ahorro de batería deben medirse en los teléfonos objetivo; todavía no hay un resultado de NoMoney en hardware físico.

## Pruebas

La opción **Probar con un gasto ficticio** invoca el modelo instalado directamente, sin el analizador de respaldo, con “Gasté 12 dólares en café desde Efectivo”, una cuenta y una categoría ficticias. Muestra si el tipo, monto y moneda eran correctos, el tiempo transcurrido, RAM física y backend. No crea movimientos ni toca datos financieros reales.

Para una prueba de instalación y funcionamiento real:

1. En un dispositivo ARM64 con espacio libre, abrir Ajustes y comprobar que el modelo aparece desactivado.
2. Descargar o importar Qwen y activarlo. Si se cancela o se prueba con un archivo distinto, no debe quedar activable.
3. Ejecutar la prueba ficticia en modo avión; debe mostrar un resultado local coherente y no cambiar ninguna cuenta. Repetir cinco veces, medir tiempos y memoria con `adb shell dumpsys meminfo com.nomoney.android` antes y después. Una prueba falsa es un fallo del modelo/runtime, no razón para aprobarlo.
4. Probar dictado con una cuenta USD ficticia, preparar un movimiento y verificar que requiere confirmación antes de aparecer en el libro. Cambiar de perfil y repetir. Probar sugerencias y una cuenta/categoría inexistente.
5. Desactivar el modelo: el flujo normal y el registro sin IA deben seguir disponibles. Eliminar los pesos y repetir la prueba con Gemma si el equipo cumple el mínimo.

Los tests de VerifiedModelFile verifican tamaño, checksum, publicación atómica, conservación de una instalación previa y limpieza al cancelar. Se compilaron directamente las clases del adaptador con Kotlin 2.3.10, el AAR real de LiteRT-LM 0.20.1 y android.jar del SDK 37; las pruebas JVM pasaron. La compilación Android completa, la carga de pesos en un dispositivo y las mediciones de calidad/consumo todavía requieren verificación. No se certifica rendimiento de los modelos solo por contar con una biblioteca compatible. El backend [LLGuidance](https://github.com/guidance-ai/llguidance/blob/main/docs/json_schema.md) declara compatibilidad con uniones de tipos, enum y additionalProperties; la prueba nativa con cada archivo debe confirmar el esquema concreto.
