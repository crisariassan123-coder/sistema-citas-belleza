# =============================================================================
# Imagen de la aplicación para producción (Render)
# Se construye en dos etapas: en la primera se compila con Maven y en la segunda
# solo se copia el .jar a una imagen ligera con el JRE, sin código fuente ni Maven.
# =============================================================================

# --- Etapa 1: compilación ---
FROM eclipse-temurin:25-jdk AS compilacion
WORKDIR /app

# Se copian primero los archivos de Maven para que Docker reutilice la capa de
# dependencias mientras el pom.xml no cambie (las compilaciones siguientes son más rápidas)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Se compila sin pruebas: necesitan PostgreSQL y ya se ejecutan en GitHub Actions
COPY src/ src/
RUN ./mvnw -B -q package -DskipTests

# --- Etapa 2: ejecución ---
FROM eclipse-temurin:25-jre
WORKDIR /app

# Se ejecuta con un usuario sin privilegios en lugar de root
RUN useradd --system --uid 1001 salon
COPY --from=compilacion /app/target/*.jar app.jar
USER salon

# Se ajusta la memoria para el plan gratuito de Render (512 MB): heap al 55 % de la RAM,
# recolector de basura ligero, solo el compilador rápido y límites a las áreas fuera del heap
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=55 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k -XX:ReservedCodeCacheSize=48m -XX:MaxMetaspaceSize=128m"

# Render indica el puerto en la variable PORT; application.properties la lee (8080 por defecto)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
