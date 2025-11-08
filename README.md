# AURA — Chatbot de Consola (Java)

**AURA** es un chatbot interactivo en consola desarrollado en **Java 11+**, que utiliza la **API de OpenAI** (Chat Completions) para mantener conversaciones naturales y personalizables.  
Incluye un sistema de **roles**, **colores ANSI**, **configuración en tiempo real**, **historial de conversación**, y **guardado a fichero**.

---

## Características principales

- ✅ **Multimodalidad de roles** (asistente, profesor, técnico, divertido, sabio o personalizado)
- 🎨 **Interfaz de consola con colores ANSI** y estética “futurista profesional”
- 💬 **Historial completo de conversación** con opción de guardarlo en un archivo `.txt`
- ⚙️ **Configuración dinámica en tiempo real** (modelo, rol, temperatura)
- 🔐 **Seguridad:** la clave API **no se guarda en el código**
- 💾 **Compatibilidad total** con cualquier sistema operativo que soporte Java 11 o superior

---

## Requisitos previos

Antes de ejecutar el chatbot, asegúrate de tener instalado:

- ☕ **Java 11 o superior**
- 🌍 **Conexión a Internet**
- 🔑 Una **clave API válida de OpenAI**

---

## Configurar la clave API

El programa **no incluye la clave API** por seguridad.  
Debes establecerla como **variable de entorno** antes de ejecutar.

### En Windows (CMD)
```bash
setx OPENAI_API_KEY "tu_clave_aqui" 
javac.ChatbotConsole.java
java.ChatbotConsole
