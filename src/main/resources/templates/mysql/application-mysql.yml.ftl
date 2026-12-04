spring:
  datasource:
    url: jdbc:mysql://${r"${DB_HOST:localhost}"}:${r"${DB_PORT:3306}"}/${artifactId}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
    username: ${r"${DB_USER:root}"}
    password: ${r"${DB_PASSWORD:root}"}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
