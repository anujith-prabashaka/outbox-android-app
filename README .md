# Outbox: Offline-First Android Blogging App

Outbox is an offline-first Android blogging app built in Java. It lets users write and manage blog posts without needing an internet connection, with secure local authentication and an accessible, consistent UI.

> Portfolio project for **6CS027 – Secure Mobile Application Development**, BSc (Hons) Computing, CINEC Campus in partnership with the University of Wolverhampton.

---

## Table of Contents

1. [Overview](#overview)
2. [Features](#features)
3. [Tech Stack](#tech-stack)
4. [UI/UX Design](#uiux-design)
5. [Security](#security)
6. [Documentation and UML Diagrams](#documentation-and-uml-diagrams)
7. [Project Structure](#project-structure)
8. [Screenshots](#screenshots)
9. [Getting Started](#getting-started)
10. [Future Improvements](#future-improvements)
11. [Author](#author)

---

## Overview

Many blogging apps stop working without a stable internet connection. Outbox is designed **offline-first**: everything the user needs to write, edit and manage posts is stored locally on the device, so the app works anywhere.

## Features

- **Offline-first design:** write and manage posts without internet access
- **User authentication:** register and log in using local SQLite-based authentication
- **Create, edit and delete blog posts**
- **Clean, consistent UI** designed across **21 screens**
- **Accessible colour palette** meeting **WCAG AA** contrast standards

*(Add or remove features to match your final app, for example drafts, categories, search or image attachments.)*

## Tech Stack

| Area | Technologies |
|------|--------------|
| Language | Java |
| Platform | Android (Android Studio) |
| Local Database | SQLite |
| UI Design | Figma |
| Documentation | draw.io (UML diagrams) |
| Build System | Gradle |

## UI/UX Design

- The interface was first designed in **Figma**, then implemented in Android Studio.
- The design system grew from 9 to **21 screens** after lecturer feedback.
- Colours were checked and corrected to meet **WCAG AA contrast** requirements, so text stays readable for users with visual impairments.

## Security

- User accounts are handled through **SQLite-based authentication**, as required by the module.
- Data is stored locally on the device.

*(Add any extra measures you used, such as password hashing, input validation or session handling.)*

## Documentation and UML Diagrams

The project includes a full set of UML diagrams created in draw.io:

- Use Case diagram
- Class diagram
- ER diagram (Chen notation)
- Sequence diagrams
- Activity diagrams

*(Optional: add a `docs/` folder with the diagram images and link them here.)*

## Project Structure

```
outbox/
├── app/
│   └── src/main/
│       ├── java/          # Activities, adapters, database helper, models
│       ├── res/           # Layouts, drawables, colours, strings
│       └── AndroidManifest.xml
├── docs/                  # UML diagrams and design files
├── screenshots/           # Images used in this README
├── build.gradle
├── settings.gradle
├── .gitignore
└── README.md
```

*(Update the folder names to match your actual project.)*

## Screenshots

| Login | Home |
|-------|------|
| ![Login](screenshots/login.png) | ![Home](screenshots/home.png) |

| Create Post | Post Details |
|-------------|--------------|
| ![Create Post](screenshots/create-post.png) | ![Post Details](screenshots/post-details.png) |

*(Add your screenshots to the `screenshots/` folder and match these file names.)*

## Getting Started

### Prerequisites

- Android Studio (Ladybug or newer)
- JDK 11 or higher
- An Android emulator or a physical Android device

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/anujith-prabhashaka/outbox-android-app.git
   ```

2. **Open in Android Studio**
   - Choose **File → Open** and select the cloned folder.
   - Wait for Gradle to finish syncing.

3. **Run the app**
   - Select an emulator or connected device.
   - Click **Run ▶**.

## Future Improvements

- Cloud sync when an internet connection is available
- Rich text formatting for posts
- Search and categories for posts
- Dark mode

## Author

**T.M. Anujith Prabhashaka Thennakoon**
BSc (Hons) Computing, CINEC Campus | University of Wolverhampton

- GitHub: [@anujith-prabhashaka](https://github.com/anujith-prabhashaka)
- LinkedIn: *(add your LinkedIn profile link here)*

## License

This project was developed for academic purposes as part of the 6CS027 module.
