const { app, BrowserWindow, Menu } = require("electron");
const path = require("path");
function createWindow(){
  const win = new BrowserWindow({ width: 1366, height: 860, minWidth: 900, minHeight: 600, title: "PV String T&C", icon: path.join(__dirname, "icon.png"),
    webPreferences: { contextIsolation: true, webSecurity: false } });
  Menu.setApplicationMenu(null);
  win.loadFile(path.join(__dirname, "index.html"));
}
app.whenReady().then(createWindow);
app.on("window-all-closed", () => app.quit());
