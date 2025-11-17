FROM openjdk:25-ea-oracle

ENV TZ=America/Sao_Paulo
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

WORKDIR /app

COPY target/sistema_controle_equipamentos.jar /app/sistema_controle_equipamentos.jar

EXPOSE 8080

CMD ["java", "-jar", "/app/sistema_controle_equipamentos.jar"]