# Starts the whole stack on Windows, each service in its own window.
# Build first:  mvn package -DskipTests   (and once:  cd frontend; npm install)
# Kafka: by default starts the in-process dev broker. Pass -DockerKafka to use docker-compose instead.
param([switch]$DockerKafka)

$root = $PSScriptRoot

function Start-Jar($name) {
    $jar = Join-Path $root "$name\target\$name-0.0.1-SNAPSHOT.jar"
    if (-not (Test-Path $jar)) { throw "Missing $jar - run 'mvn package -DskipTests' first." }
    Start-Process powershell -ArgumentList '-NoExit', '-Command', "`$Host.UI.RawUI.WindowTitle='$name'; java -jar '$jar'"
}

function Wait-Port($port, $label) {
    Write-Host "Waiting for $label on :$port ..." -NoNewline
    while (-not (Test-NetConnection localhost -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        Start-Sleep 2; Write-Host '.' -NoNewline
    }
    Write-Host ' up'
}

if ($DockerKafka) {
    docker compose -f (Join-Path $root 'docker-compose.yml') up -d kafka
} else {
    Start-Jar 'kafka-broker'
}
Wait-Port 9092 'Kafka'

Start-Jar 'discovery-server'
Wait-Port 8761 'Eureka'

foreach ($s in 'product-service', 'inventory-service', 'order-service', 'payment-service', 'api-gateway') {
    Start-Jar $s
}
Wait-Port 8080 'API gateway'

Start-Process powershell -ArgumentList '-NoExit', '-Command', "`$Host.UI.RawUI.WindowTitle='frontend'; cd '$root\frontend'; npm run dev"

Write-Host ''
Write-Host 'Services take ~30-60s more to register with Eureka. Then open:'
Write-Host '  Shop             http://localhost:5173'
Write-Host '  Eureka dashboard http://localhost:8761'
