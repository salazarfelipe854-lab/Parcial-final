# NóminaLibre — Parcial tercer corte (Programación 1)

| | |
|---|---|
| **Estudiante** | julian felipe salazar jaime |
| **Variante** | 3 — Nómina *NóminaLibre* |
| **Patrón de diseño** | Observer |
| **Motor de base de datos** | SQLite (archivo `nomina.db`, driver `org.xerial:sqlite-jdbc`) |
| **Interfaz gráfica** | Java Swing |
| **Lenguaje / build** | Java 17 o superior, Maven |

## Cómo ejecutar

**Desde el IDE (NetBeans, IntelliJ, Eclipse o VS Code):** abrir la carpeta del proyecto como proyecto Maven
(el IDE descarga el driver de SQLite) y ejecutar la clase `nominalibre.Main`.

**Desde la consola** (requiere JDK 17+ y Maven):

```bash
mvn clean package
java -jar target/nominalibre.jar
```

`mvn clean package` también corre las pruebas automáticas de los casos del enunciado (`CasosPruebaTest`).

La base de datos **no hay que crearla a mano**: al iniciar, la aplicación ejecuta el script
[`database/nomina.sql`](database/nomina.sql) y crea `nomina.db` en la carpeta desde donde se ejecuta.
Como el script usa `CREATE TABLE IF NOT EXISTS`, al cerrar y volver a abrir los datos se conservan.
Para empezar de cero basta con borrar `nomina.db`.

## Estructura

```
database/nomina.sql          Script de la BD: tablas trabajador y pago con sus llaves (R1)
src/main/java/nominalibre/
├── Main.java                Arma las capas y abre la ventana
├── modelo/                  Trabajador (abstracta), Planta, Contratista, PorHoras,
│                            Bonificable (interface), TipoTrabajador, DatosTrabajador, Pago, TotalPorTipo
├── excepciones/             DocumentoInvalidoException, SalarioInvalidoException, HorasInvalidasException,
│                            NombreInvalidoException, FechaInvalidaException, LiquidacionDuplicadaException,
│                            EntradaInvalidaException, PersistenciaException (todas heredan de NominaException)
├── persistencia/            ConexionBD, TrabajadorDAO / PagoDAO (interfaces) y sus implementaciones JDBC
├── patron/                  Observer: Liquidador (sujeto), PagoObserver, ContabilidadObserver, AlertaObserver
├── servicio/                NominaServicio (documento repetido y consultas)
├── util/                    Formato de pesos y fechas
└── vista/                   VentanaPrincipal y modelos de tabla (solo muestra y captura datos)
src/test/java/nominalibre/CasosPruebaTest.java   Casos de prueba 1 a 9 automatizados
```

## Uso de la ventana

- **Trabajadores:** elegir el tipo (se habilitan solo sus campos), llenar y **Guardar**. Seleccionar una fila
  carga el trabajador en el formulario para **Guardar cambios** o **Eliminar** (pide confirmación y borra también sus pagos).
- **Liquidación y pagos:** elegir la fecha de liquidación (el mes liquidado es el de esa fecha) y
  **Liquidar trabajador** o **Liquidar todos los pendientes**. La casilla *AlertaObserver* quita o vuelve a agregar
  la alerta. Los trabajadores por horas se liquidan con las horas del mes registradas en su ficha.
  Al cerrar la aplicación, `ContabilidadObserver` muestra el total liquidado en la sesión.
- **Consultas:** elegir mes y año y ejecutar a) total de la nómina por tipo o b) trabajadores sin pago liquidado.

## Resultados esperados de los casos de prueba (noviembre de 2026, fecha 2026-11-30)

| Caso | Trabajador | Pago | Bono | Total |
|---|---|---:|---:|---:|
| 1 | Planta 1012345678 (7 años → 7 %) | $2.900.000 | $203.000 | $3.103.000 |
| 2 | Planta 52123456 (1 año → 1 %, sin auxilio) | $2.900.000 | $29.000 | $2.929.000 |
| 3 | Contratista 80765432 (genera alerta) | $8.455.000 | $0 | $8.455.000 |
| 4 | Por horas 1033221100, 182 h (12 años → tope 10 %) | $4.125.000 | $412.500 | $4.537.500 |

- Caso 5: `SalarioInvalidoException`. Caso 6: `DocumentoInvalidoException`. Caso 7: `HorasInvalidasException`.
- Caso 8: sin la alerta, el contratista se liquida en diciembre ($8.455.000) y no aparece alerta.
- Consulta a) noviembre 2026: Planta $6.032.000, Contratista $8.455.000, Por horas $4.537.500, total **$19.024.500**.
