# Installation — Windows

## Méthode 1 : Installeur (recommandé)
1. Téléchargez `TurboFFMPEG-Setup-x.y.z.exe` depuis la page **Releases** GitHub.
2. Exécutez-le, suivez l'assistant (choix du dossier, raccourcis).
3. FFmpeg est embarqué dans l'installeur — rien d'autre à installer.

> SmartScreen peut afficher un avertissement (application non signée numériquement).
> Cliquez sur « Informations complémentaires » → « Exécuter quand même ».
> Pour lever cela, achetez une signature de code (certificat EV/OV).

## Méthode 2 : Version portable (.zip)
Décompressez l'archive et lancez `TurboFFMPEG.exe` — aucune installation requise.

## Méthode 3 : Depuis le code source
```powershell
winget install Python.Python.3.12
git clone https://github.com/VOTRE_COMPTE/TurboFFMPEG.git
cd TurboFFMPEG
py -m venv .venv ; .\.venv\Scripts\activate
pip install -r requirements.txt
python main.py            # GUI   |   python cli.py --help (CLI)
```
FFmpeg requis : `winget install Gyan.FFmpeg` puis redémarrez le terminal.

## Construire l'exécutable soi-même
```powershell
pip install pyinstaller
python tools/make_icons.py
pyinstaller --noconfirm --windowed --name TurboFFMPEG --add-data "app;app" --icon packaging/windows/app.ico main.py
packaging\windows\build_exe.bat   # ou Inno Setup : iscc packaging\windows\installer.iss
```
