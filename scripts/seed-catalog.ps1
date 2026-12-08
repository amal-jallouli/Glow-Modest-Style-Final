# =====================================================================
#  Glow & Modest Style - mise a jour du catalogue (produits 1 a 42)
#  Passe uniquement par l'API existante du Catalog Service via le Gateway :
#    GET  /api/catalog/products/{id}   -> le produit existe-t-il ?
#    PUT  /api/catalog/products/{id}   -> mise a jour (categorie detaillee, image...)
#    POST /api/catalog/products        -> creation des nouveaux produits
#  Aucun code backend n'est modifie. Le script peut etre relance sans risque.
#
#  Utilisation (dans le dossier du projet, conteneurs demarres) :
#    powershell -ExecutionPolicy Bypass -File .\scripts\seed-catalog.ps1
# =====================================================================
param([string]$Gateway = "http://localhost:8087")

$ErrorActionPreference = "Stop"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$api = "$Gateway/api/catalog/products"

# Lecture du fichier en UTF-8 (accents)
$products = [System.IO.File]::ReadAllText((Join-Path $here "catalog-products.json"), [System.Text.Encoding]::UTF8) | ConvertFrom-Json

function Read-Utf8Json($response) {
    $bytes = $response.RawContentStream.ToArray()
    return ([System.Text.Encoding]::UTF8.GetString($bytes) | ConvertFrom-Json)
}

function Send-Product($method, $uri, $product) {
    $body = [ordered]@{
        name        = $product.name
        description = $product.description
        category    = $product.category
        brand       = $product.brand
        price       = $product.price
        currency    = $product.currency
        imageUrl    = $product.imageUrl
    } | ConvertTo-Json -Compress
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($body)
    $response = Invoke-WebRequest -Method $method -Uri $uri -Body $bytes `
        -ContentType "application/json; charset=utf-8" -UseBasicParsing
    return (Read-Utf8Json $response)
}

$created = 0; $updated = 0; $mismatch = 0
foreach ($product in $products) {
    $exists = $true
    try {
        Invoke-WebRequest -Uri "$api/$($product.id)" -UseBasicParsing | Out-Null
    } catch {
        if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 404) { $exists = $false }
        else { throw "Le catalogue ne repond pas ($api). Les conteneurs sont-ils demarres ? $($_.Exception.Message)" }
    }

    if ($exists) {
        $result = Send-Product "Put" "$api/$($product.id)" $product
        $updated++
        Write-Host ("  mis a jour  #{0,-3} {1}" -f $result.id, $result.name)
    } else {
        $result = Send-Product "Post" $api $product
        $created++
        if ([int]$result.id -ne [int]$product.id) {
            $mismatch++
            Write-Warning ("Produit '{0}' cree avec l'id {1} au lieu de {2} : son stock partenaire ne correspondra pas." -f $result.name, $result.id, $product.id)
        } else {
            Write-Host ("  cree        #{0,-3} {1}" -f $result.id, $result.name)
        }
    }
}

Write-Host ""
Write-Host "Termine : $created produit(s) cree(s), $updated mis a jour." -ForegroundColor Green
if ($mismatch -gt 0) {
    Write-Warning "$mismatch produit(s) n'ont pas l'identifiant attendu (catalogue deja modifie a la main ?)."
}
