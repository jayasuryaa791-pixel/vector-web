# Build the React frontend with the lockfile committed in the repository.
FROM node:24-alpine AS frontend-build
WORKDIR /src/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Compile the dependency-free Java sources.
FROM eclipse-temurin:17-jdk-alpine AS backend-build
WORKDIR /src/backend
COPY backend/ ./
RUN chmod +x build.sh && ./build.sh

# Small runtime image; PostgreSQL driver is runtime-only (JDBC API is in the JDK).
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache curl && curl -fsSL https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar -o /app/postgresql.jar && apk del curl
COPY --from=backend-build /src/backend/vector-api.jar /app/vector-api.jar
COPY --from=frontend-build /src/frontend/dist /app/web
ENV VECTOR_PORT=8080 VECTOR_BIND=0.0.0.0 VECTOR_WEB_DIR=/app/web VECTOR_DATA_DIR=/tmp/vector-data
EXPOSE 8080
CMD ["java", "-cp", "/app/vector-api.jar:/app/postgresql.jar", "com.vector.api.ApiServer"]
