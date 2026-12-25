# NoMoney — screen corrections and debt management
Mixed worktree; commits and push authorized after corrections. No device changes. No migration test.

## Specs
S1. «quita la donut del home es la cosa mas estupida que he visto en mi vida porque tendria un donut de gastos por categoria tan feo alli para eso esta la vista de portes»
S2. «en la vista de cuentas cuando entro a una no tienes espacio entre secciones el titulo saldo botones selector de mes buscar y los movimientos  no hay espacio entre ellos recuerda siempre dejar espacio respetando los patrones y convenciones que llevamos a lo largo del proyecto ademas la lista tiene espacios entre dias fijate como ya funciona la lista de gastos general no reutilizaste esa misma?»
S3. «para registrar gastos y categorias quitaste el scroll horizontal pero no me gusta como lo manejas es poco estetico  preferiria tener un toggle para cuentas y que esté justo debajo del numero de la cantidad me parece mas estetico o a abajo donde ya esta a un lado el toggle de cuenta y del otro lado el toggle de categoria y que se abran hacia abajo y que incluya un buscador para buscarlo por palabra.»
S4. «en la vista de gastos por confirmar los botones estan super mal no tienen los mismos estilos que los botones de toda la app, son muy grandes y se ven muy distintos a los demas botones del resto de la app.»
S5. «siento que los botones de la vista compromiso siguen siendo muy grandes y me parece poco estetico y poco nomoney ademas teemos que darle mas espacio entre secciones al igual que el resto de la app, mas margen vertical entre secciones por favor.»
S6. «cuando escojo la tasa en el placeholder ya deberia estar llena por default con la tasa del dia equivalente o seleccionar con un boton la tasa pero que la puedas editar igualmente, en la vista registrar entrega. aunque igualmente no entiendo los campos tasa confirmada y confirma el equivalente y monto real  esto solo cuando se trata de hacer entrega en una moneda distinta a la marcada inicialmente»
S7. «tampoco veo una entrada para borrar deudas o editar»; «Archivar y conservar los movimientos (recomendado)»; «Nombre e importe acordado (recomendado)». «Retirar el compromiso de la lista activa tras confirmar, sin borrar movimientos ni cambiar el saldo de las cuentas.» «Mantener la moneda, el sentido de la deuda y las operaciones históricas. No permitir un acuerdo menor que lo entregado.»
S8. «por confirmar presupuesto y deudas usan el mismo emoji cuando deberian usar distintas»

S9. «en lista de compras no es bueno poner un precio fijo todos los dias en venezuela cambian los precios asi que cada mercado los mismos productos tendran precios distintos»; «Precio opcional por compra (recomendado)» «Anotas producto y cantidad. En el mercado puedes poner o cambiar el precio de esa compra. El total indica cuántos precios faltan, sin asumir que son cero.»

S10. «hay dos tareas mayores que me siguen preocupando, la convencion dentro del codigo de la app, que tan reutilizable es, si todavia se esta respetando sus principios arquitectonicos, y si estas creando funciones repetidas no respetas dry y/o no estas usando funciones ya creadas para ahorrarte trabajo.»
S11. «la segunda gran tarea es commitear todo este trabajo que llevamos y pushearlo y subir un apk dentro del repo en builds, con el versionado que llevamos, actualmente cuando terminemos esta ronda de correcciones seria 0.2.5»
S12. «que mas cosas hay pendientes del routmap que mas sigue tengo algunas ideas nuevas para funcionalidades que necesitamos algunas mas y otras menos importantes pero necesito inventariar las que ya estan en el routmap para que actualicemos ese routmap»

## Tasks
T1 [S1] Home chart removal — parent, verified, f9d1934
T2 [S2] Account spacing and history — parent, pending verification, 3bcb5ba
T3 [S3] Expense selectors — parent, pending verification, 53a2eee
T4 [S4,S8] Pending controls and distinct icons — parent, verified, 29c6c1c, f3e0e33
T5 [S5,S6] Debt spacing and currency inputs — parent, pending verification, 0fd911e, f3e0e33
T6 [S7] Edit and archive commitments — parent, pending verification, 8f725e8, 281fc27, 0fd911e
T8 [S9] Optional price per purchase — parent, pending verification, 3f48028
T7 [S1-S9] Verify integrated changes — stopped by request; incomplete

T9 [S10] Architecture and reuse audit — sampled, reported
T10 [S12] Roadmap inventory — reported, read-only
T11 [S11] Version configured, package, commit and push — parent, version d0e5a56, APK 9f4ec04; push pending

## Log
L1. «quita la donut del home es la cosa mas estupida que he visto en mi vida porque tendria un donut de gastos por categoria tan feo alli para eso esta la vista de portes

en la vista de cuentas cuando entro a una no tienes espacio entre secciones el titulo saldo botones selector de mes buscar y los movimientos  no hay espacio entre ellos recuerda siempre dejar espacio respetando los patrones y convenciones que llevamos a lo largo del proyecto ademas la lista tiene espacios entre dias fijate como ya funciona la lista de gastos general no reutilizaste esa misma?


para registrar gastos y categorias quitaste el scroll horizontal pero no me gusta como lo manejas es poco estetico  preferiria tener un toggle para cuentas y que esté justo debajo del numero de la cantidad me parece mas estetico o a abajo donde ya esta a un lado el toggle de cuenta y del otro lado el toggle de categoria y que se abran hacia abajo y que incluya un buscador para buscarlo por palabra.

en la vista de gastos por confirmar los botones estan super mal no tienen los mismos estilos que los botones de toda la app, son muy grandes y se ven muy distintos a los demas botones del resto de la app.

siento que los botones de la vista compromiso siguen siendo muy grandes y me parece poco estetico y poco nomoney ademas teemos que darle mas espacio entre secciones al igual que el resto de la app, mas margen vertical entre secciones por favor.

cuando escojo la tasa en el placeholder ya deberia estar llena por default con la tasa del dia equivalente o seleccionar con un boton la tasa pero que la puedas editar igualmente, en la vista registrar entrega. aunque igualmente no entiendo los campos tasa confirmada y confirma el equivalente y monto real  esto solo cuando se trata de hacer entrega en una moneda distinta a la marcada inicialmente»
L2. «tampoco veo una entrada para borrar deudas o editar»; «Archivar y conservar los movimientos (recomendado)»; «Nombre e importe acordado (recomendado)»
L3. «por confirmar presupuesto y deudas usan el mismo emoji cuando deberian usar distintas»
L4. «en lista de compras no es bueno poner un precio fijo todos los dias en venezuela cambian los precios asi que cada mercado los mismos productos tendran precios distintos»; «Precio opcional por compra (recomendado)»

L5. «hay dos tareas mayores que me siguen preocupando, la convencion dentro del codigo de la app, que tan reutilizable es, si todavia se esta respetando sus principios arquitectonicos, y si estas creando funciones repetidas no respetas dry y/o no estas usando funciones ya creadas para ahorrarte trabajo.

la segunda gran tarea es commitear todo este trabajo que llevamos y pushearlo y subir un apk dentro del repo en builds, con el versionado que llevamos, actualmente cuando terminemos esta ronda de correcciones seria 0.2.5

que mas cosas hay pendientes del routmap que mas sigue tengo algunas ideas nuevas para funcionalidades que necesitamos algunas mas y otras menos importantes pero necesito inventariar las que ya estan en el routmap para que actualicemos ese routmap»

L6. «continue»; «continue y retoma». Resumed on feat/nomoney-0.2.5. Reproduced the Home legend and identical menu icons. Roadmap v0.2 lists six delivered groups and one pending automation item; the four Home shortcuts were discarded. Android previously declared versionName 1.0, versionCode 1; no local builds/ precedent.

L7. «retoma las actividades». Home 8 behavior and 4 reviewed screenshots passed. Pending controls passed. Sample audit covered 541 files and 10 duplicate candidates. Job 7: 76 focused tests passed (10 persistence, 13 reporting, 20 backup, 33 feature); Android tests blocked by unsupported Chip leadingIcon in Accounts. Version 0.2.5 (2) configured only.
L8. «puedes hacer todas las actividades en paralelo? para terminar rapido»; «no hagas testing ni pruebas  avanza rapido que ya me voy». Removed unsupported Chip arguments, requested cancellation of job 8; independent reviewer returned no verdict. No additional tests. Assemble debug and prepare release commits in parallel.
L9. GGA blocked the first commit: Claude login expired. Security slice staged; no push. Resume after interactive claude auth login. Keep migration registrations with corresponding schema changes when splitting commits.
L10. assembleDebug and copy succeeded (exit 0): builds/NoMoney-0.2.5-debug.apk. No device changes or final testing. Local only.
L11. «bypasea gga». Per-commit exception for this release only; leave hook and configuration unchanged.
L12. Mixed backlog split by capability: storage through core UI ac96588..f7dedaf, feature and Android integration 3bcb5ba..f3e0e33, roadmap and references 8cb1aa1, APK 9f4ec04. Large slices include accumulated implementation, schema snapshots and binaries. Single feature branch; no merge. Final Android behavior remains unverified at user request.
