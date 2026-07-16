# Propuesta: Backend Serverless en AWS para Biyuyito

> Mini-proyecto de aprendizaje de Lambda (sync/async), SNS, SQS y el ecosistema AWS,
> con casos de uso reales sobre los datos de Biyuyito (my-finances).
> Sugerencia: repositorio separado (`biyuyito-events`), infraestructura como código
> (SAM o Terraform) desde el día uno — nada de recursos creados a mano en la consola.

## Arquitectura base: Financial Events Pipeline

1. **API Gateway + Lambda síncrona** (`ingest-transaction`)
   - La app sube una transacción o un batch (p. ej. el export JSON de `shared/backup`).
   - Valida y responde de inmediato.
   - Aprendizaje: request/response, timeouts, cold starts, manejo de errores en línea.

2. **SNS topic** (`transaction-events`)
   - La Lambda de ingesta publica el evento.
   - Fan-out a varios consumidores sin acoplar el productor.

3. **Colas SQS suscritas al topic**, cada una con su Lambda asíncrona:
   - `balance-alerts-queue` → recalcula si alguna cuenta cruzó el threshold
     (lógica ya existente en `BalanceAlertService`, portada o simulada).
   - `monthly-report-queue` → agrega gastos por categoría y guarda el reporte en **S3**.

4. **DLQ en cada cola**
   - Aprendizaje clave: reintentos, idempotencia (evento duplicado), visibility timeout,
     entrega at-least-once.

5. **EventBridge Scheduler** (opcional)
   - Dispara un backup mensual automático.

Servicios cubiertos: API Gateway, Lambda sync/async, SNS, SQS, DLQ, S3, EventBridge,
IAM, CloudWatch. Todo dentro del free tier con uso cuidadoso.

## Funcionalidades propuestas (con valor real)

### 1. Asesor financiero con Bedrock
- Enviar al modelo **agregados**, no transacciones crudas: gastos por categoría del mes,
  comparativa contra los 3 meses anteriores, ratio ingreso/gasto, tags.
- El modelo detecta patrones (p. ej. "el gasto en delivery subió 40% y coincide con
  fines de semana"), sugiere presupuestos y genera un resumen mensual narrado.
- Bonus con Debt Mode: priorizar qué deuda atacar primero (avalanche vs snowball)
  con números reales del usuario.

### 2. Detección de anomalías
- Lambda asíncrona que compara cada transacción nueva contra el historial:
  monto inusual para la categoría, gasto duplicado, suscripción que subió de precio.
- No requiere IA: estadística simple (desviación estándar por categoría).
- Una de las funcionalidades más útiles en apps de finanzas personales.

### 3. Detector de suscripciones recurrentes
- Identificar pagos repetidos con el mismo monto/comercio cada ~30 días.
- Salida: "estás pagando $X/mes en suscripciones; estas 3 no se usan hace meses".
- Funcionalidad por la que las apps comerciales cobran.

### 4. Proyección de flujo de caja
- Con ingresos recurrentes (income sources del onboarding) y gastos históricos,
  proyectar: "a este ritmo llegás a fin de mes con $X" o "en 6 meses alcanzás tal meta".
- El cálculo es determinístico; Bedrock solo narra el resultado.

### 5. Digest mensual por email
- EventBridge (cron mensual) → Lambda agrega datos → Bedrock genera el análisis →
  SES envía el email.
- Cierra el ciclo completo del ecosistema.

## Orden recomendado

Arrancar con el **digest mensual con Bedrock** (features 1 + 5 combinadas): obliga a
construir la capa de agregación que después alimenta anomalías, suscripciones y
proyecciones como iteraciones sobre la misma base.

## Consideración de arquitectura (previa a escribir código)

Definir el **contrato de datos** entre Biyuyito y la nube:
- Qué se exporta y con qué schema (versionado).
- Anonimización: Bedrock no necesita nombres de cuentas bancarias, solo categorías
  y montos.
