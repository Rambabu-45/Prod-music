$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

$backendPython = Join-Path $root "backend\.venv\Scripts\python.exe"
if (-not (Test-Path $backendPython)) {
  throw "Backend virtual environment not found at $backendPython"
}

Write-Host "Starting GlassMusic backend on http://127.0.0.1:8000 ..."
$backendProc = Start-Process -FilePath $backendPython `
  -ArgumentList "-m", "uvicorn", "main:app", "--host", "127.0.0.1", "--port", "8000" `
  -WorkingDirectory (Join-Path $root "backend") `
  -PassThru

try {
  Write-Host "Starting GlassMusic frontend on http://localhost:5173 ..."
  npm --prefix (Join-Path $root "frontend") run dev
} finally {
  if ($backendProc -and -not $backendProc.HasExited) {
    Stop-Process -Id $backendProc.Id -Force
  }
}
