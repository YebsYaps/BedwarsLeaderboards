import { createRoot } from "react-dom/client";
import "typeface-minecraft";
import App from "./App.jsx";
import "./styles/base.css";
import "./styles/table.css";
import "./styles/podium.css";

createRoot(document.getElementById("root")).render(<App />);
