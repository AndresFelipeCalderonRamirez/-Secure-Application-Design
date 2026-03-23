# Secure App - Taller de Arquitectura Empresarial

## Video de demostración
https://youtu.be/2ytAK6OTmjU![img.png](img.png)

---

## Arquitectura

```
[Browser]
    |
    | HTTPS :443 (Let's Encrypt)
    ▼
[Server 1 - Apache EC2]
  IP Pública: 54.161.38.195
  Dominio:    andrestdse.duckdns.org
  Sirve:      HTML + JS cliente
  Proxy:      /api/* → Spring (IP privada)
    |
    | HTTPS interno :6700 (PKCS12)
    ▼
[Server 2 - Spring Boot EC2]
  IP Privada: 172.31.29.115
  Puerto:     6700 (HTTPS)
  API REST:   /api/registro, /api/login
  Seguridad:  BCrypt (cost factor 12)
```

---

## Características de seguridad

- **TLS en Apache** — Certificado Let's Encrypt válido vía Certbot
- **TLS en Spring** — Keystore PKCS12 con certificado autofirmado
- **Proxy inverso** — Apache enruta `/api/*` a Spring internamente
- **BCrypt** — Contraseñas hasheadas con cost factor 12 (~250ms por hash)
- **HTTPS forzado** — Redirección automática de HTTP a HTTPS
- **SELinux** — Habilitado en Amazon Linux 2023

---

## Requisitos previos

- Cuenta AWS con dos instancias EC2 (Amazon Linux 2023)
- Dominio apuntando a la IP del servidor Apache (se usó DuckDNS)
- Java 17
- Maven 3.x
- Llave `.pem` para SSH

---

## Despliegue — Server 1 (Apache)

### 1. Conectarse al servidor

```bash
ssh -i "LIMBUSCOMPANY.pem" ec2-user@54.161.38.195
```

### 2. Instalar Apache

```bash
sudo dnf update -y
sudo dnf install -y httpd mod_ssl
sudo systemctl enable --now httpd
```

### 3. Instalar certificado TLS con Let's Encrypt

```bash
sudo dnf install -y python3-certbot-apache
sudo certbot --apache -d andrestdse.duckdns.org
```

### 4. Configurar proxy inverso hacia Spring

```bash
sudo tee /etc/httpd/conf.d/andrestdse-le-ssl.conf > /dev/null <<'EOF'
<IfModule mod_ssl.c>
<VirtualHost *:443>
    ServerName andrestdse.duckdns.org
    DocumentRoot /var/www/html

    ProxyPreserveHost On
    ProxyPass /api/ https://172.31.29.115:6700/api/
    ProxyPassReverse /api/ https://172.31.29.115:6700/api/
    SSLProxyEngine on
    SSLProxyVerify none
    SSLProxyCheckPeerCN off
    SSLProxyCheckPeerName off
    SSLProxyCheckPeerExpire off

    SSLEngine on
    SSLCertificateFile /etc/letsencrypt/live/andrestdse.duckdns.org/fullchain.pem
    SSLCertificateKeyFile /etc/letsencrypt/live/andrestdse.duckdns.org/privkey.pem
    Include /etc/letsencrypt/options-ssl-apache.conf
</VirtualHost>
</IfModule>
EOF
```

### 5. Habilitar SELinux para proxy y reiniciar

```bash
sudo setsebool -P httpd_can_network_connect 1
sudo systemctl restart httpd
```

### 6. Subir el cliente HTML

```bash
sudo nano /var/www/html/index.html
# Pegar el contenido del cliente HTML+JS
```

---

## Despliegue — Server 2 (Spring Boot)

### 1. Conectarse al servidor

```bash
ssh -i "LIMBUSCOMPANY.pem" ec2-user@<IP_SPRING>
```

### 2. Instalar Java 17

```bash
sudo dnf install -y java-17-amazon-corretto
java -version
```

### 3. Empaquetar y subir el JAR (desde local)

```bash
./mvnw clean package -DskipTests

scp -i "LIMBUSCOMPANY.pem" target/untitled-1.0-SNAPSHOT.jar \
  ec2-user@<IP_SPRING>:~/
```

### 4. Crear servicio systemd

```bash
sudo tee /etc/systemd/system/spring.service > /dev/null <<'EOF'
[Unit]
Description=Spring Boot App
After=network.target

[Service]
User=ec2-user
WorkingDirectory=/home/ec2-user
ExecStart=/usr/bin/java -jar /home/ec2-user/untitled-1.0-SNAPSHOT.jar
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable spring
sudo systemctl start spring
```

---

## Endpoints API

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/registro` | Registra un usuario nuevo con contraseña hasheada |
| POST | `/api/login` | Autentica un usuario existente |

### Ejemplo registro

```bash
curl -k -X POST https://andrestdse.duckdns.org/api/registro \
  -H "Content-Type: application/json" \
  -d '{"username":"ana","password":"Clave123"}'
```

Respuesta:
```json
{"mensaje": "Registro exitoso"}
```

### Ejemplo login

```bash
curl -k -X POST https://andrestdse.duckdns.org/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"ana","password":"Clave123"}'
```

Respuesta:
```json
{"status": "ok", "user": "ana"}
```

---

## Security Groups AWS

### Apache

| Puerto | Protocolo | Origen    |
|---|---|-----------|
| 22 | TCP | 0.0.0.0/0 |
| 80 | TCP | 0.0.0.0/0 |
| 443 | TCP | 0.0.0.0/0 |

### Spring Boot

| Puerto | Protocolo | Origen    |
|---|---|-----------|
| 22 | TCP | 0.0.0.0/0 |
| 6700 | TCP | 0.0.0.0/0 |

---

## Screenshots

### Instancias EC2 en AWS

![](img/spring.png)

![](img/apache.png)
---


### Certificado

![](img/certificate.png)
---

### Registro de usuario exitoso

![](img/register.png)

---

### Login exitoso

![](img/login.png)
---



## Estructura del proyecto Spring Boot

```
src/main/java/tdse/laboratory/
├── Main.java
├── config/
│   └── SecurityConfig.java       
├── controller/
│   └── AuthController.java 
    └── HelloController.java 
├── model/
│   └── User.java               
└── repository/
    └── UserRepository.java       

src/main/resources/
├── application.properties       
└── keystores/
    └── ecikeystore.p12           
```

---

## Tecnologías utilizadas

| Tecnología | Uso |
|---|---|
| AWS EC2 | Infraestructura cloud |
| Amazon Linux 2023 | Sistema operativo |
| Apache HTTP Server 2.4 | Servidor web + proxy inverso |
| Spring Boot 3.3 | Backend REST API |
| Java 17 | Lenguaje backend |
| BCrypt | Hashing de contraseñas |
| Let's Encrypt + Certbot | Certificados TLS gratuitos |
| PKCS12 Keystore | TLS para Spring Boot |
| H2 Database | Base de datos en memoria |
| DuckDNS | DNS dinámico gratuito |
