#define MyAppName "CoinCalc"
#ifndef MyAppVersion
  #define MyAppVersion "0.4.3.2"
#endif
#define MyAppPublisher "Tebaldi"
#define MyAppURL "https://github.com/TebaldiMaster/CoinCalc"
#define MyAppExeName "coincalc.exe"

[Setup]
AppId={{6B12A93E-2B74-4A4E-8F18-9B4C3812C8F1}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}
; The old GTK edition uses the folder "CoinCalc", so this one keeps its own.
DefaultDirName={autopf}\CoinCalc Flutter
DefaultGroupName={#MyAppName}
UsePreviousGroup=no
UninstallDisplayName={#MyAppName}
AllowNoIcons=yes
LicenseFile=..\..\LICENSE
OutputDir=..\..\flutter
OutputBaseFilename=CoinCalc-flutter-windows-setup
SetupIconFile=..\..\assets\coincalc.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"
Name: "brazilianportuguese"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"
Name: "german"; MessagesFile: "compiler:Languages\German.isl"
Name: "french"; MessagesFile: "compiler:Languages\French.isl"
Name: "japanese"; MessagesFile: "compiler:Languages\Japanese.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[InstallDelete]
; Shortcuts of the versions named "CoinCalc Flutter".
Type: filesandordirs; Name: "{autoprograms}\CoinCalc Flutter"
Type: files; Name: "{autodesktop}\CoinCalc Flutter.lnk"

[Files]
Source: "..\..\flutter\build\windows\x64\runner\Release\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"
Name: "{group}\{cm:UninstallProgram,{#MyAppName}}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent
