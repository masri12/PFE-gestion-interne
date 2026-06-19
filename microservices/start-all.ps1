# ============================================================
# Script de démarrage de tous les microservices
# Ordre : discovery → gateway → client → users → notifications → reunion → interventions → routine
# ============================================================

$BASE = Split-Path -Parent $MyInvocation.MyCommand.Definition
$SERVICES = "$BASE\services"

function Start-Service {
    param([string]$Name, [string]$Jar, [int]$Port)
    Write-Host "▶  Démarrage de $Name (port $Port)..." -ForegroundColor Cyan
    Start-Process -NoNewWindow -FilePath "java" `
        -ArgumentList "-jar", $Jar `
        -RedirectStandardOutput "$BASE\logs\$Name.log" `
        -RedirectStandardError  "$BASE\logs\$Name-err.log"
}

# Création du dossier de logs
New-Item -ItemType Directory -Force -Path "$BASE\logs" | Out-Null

Write-Host ""
Write-Host "========================================" -ForegroundColor Yellow
Write-Host "   Démarrage du backend microservices   " -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Yellow
Write-Host ""

# 1. Discovery (Eureka)
Start-Service "discovery"      "$SERVICES\discovery\target\discovery-0.0.1-SNAPSHOT.jar"      8070
Write-Host "   Attente 20s pour Eureka..." -ForegroundColor Gray
Start-Sleep -Seconds 20

# 2. Gateway
Start-Service "gateway"        "$SERVICES\getaway\target\getaway-0.0.1-SNAPSHOT.jar"           8222
Start-Sleep -Seconds 5

# 3. Client Service
Start-Service "client"         "$SERVICES\client\target\client-0.0.1-SNAPSHOT.jar"             8020
Start-Sleep -Seconds 5

# 4. Users Service
Start-Service "users"          "$SERVICES\USERS\target\USERS-0.0.1-SNAPSHOT.jar"               8090
Start-Sleep -Seconds 5

# 5. Notifications Service
Start-Service "notifications"  "$SERVICES\notifications\target\notifications-0.0.1-SNAPSHOT.jar" 8050
Start-Sleep -Seconds 5

# 6. Reunion Service
Start-Service "reunion"        "$SERVICES\REUNION\target\REUNION-0.0.1-SNAPSHOT.jar"           8010
Start-Sleep -Seconds 5

# 7. Interventions Service
Start-Service "interventions"  "$SERVICES\Interventions\target\Interventions-0.0.1-SNAPSHOT.jar" 8030
Start-Sleep -Seconds 5

# 8. Routine Service
Start-Service "routine"        "$SERVICES\Routine\target\Routine-0.0.1-SNAPSHOT.jar"           8060

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "   Tous les services sont lancés !      " -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "  Eureka Dashboard : http://localhost:8070"       -ForegroundColor White
Write-Host "  API Gateway      : http://localhost:8222"       -ForegroundColor White
Write-Host "  Users            : http://localhost:8090/api/v1/Users" -ForegroundColor White
Write-Host "  Réunions         : http://localhost:8010/api/v1/Reunions" -ForegroundColor White
Write-Host "  Notifications    : http://localhost:8050/api/v1/Notifications" -ForegroundColor White
Write-Host "  Interventions    : http://localhost:8030/api/v1/Interventions" -ForegroundColor White
Write-Host "  Routine          : http://localhost:8060/api/v1/Routines" -ForegroundColor White
Write-Host "  Client           : http://localhost:8020/api/v1/Client" -ForegroundColor White
Write-Host "  MailDev UI       : http://localhost:1080"       -ForegroundColor White
Write-Host "  Zipkin           : http://localhost:9411"       -ForegroundColor White
Write-Host ""
Write-Host "  Logs dans : $BASE\logs\" -ForegroundColor Gray
