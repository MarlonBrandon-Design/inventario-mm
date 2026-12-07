# Imagen para publicar la aplicacion en la nube (Railway, Render o cualquier servidor con Docker)
FROM maven:3.9-eclipse-temurin-21 AS construccion
WORKDIR /app
COPY pom.xml .
COPY src src
COPY database database
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
# mysqldump para la copia de seguridad (AS-04)
RUN apt-get update && apt-get install -y --no-install-recommends mysql-client && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=construccion /app/target/inventario-mm-1.0.0.jar app.jar
# El proveedor de la nube pone el HTTPS (IC-01) delante; la app escucha HTTP en $PORT
ENV MM_SSL=false \
    MM_COOKIE_SEGURA=true \
    MM_INICIALIZAR_BD=true \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
