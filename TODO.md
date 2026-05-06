# Plan de Corrección del Build de Maven

1. [x] Editar pom.xml: Cambiar java.version a 21
2. [x] Eliminar directorio target/ para resolver error de clean lockeado
3. [x] Ejecutar `mvn clean install` para verificar éxito (compila, tests necesitan DB real)
4. [ ] Opcional: `mvn spring-boot:run` para app
