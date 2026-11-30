# Day 6 – TaskFlow To-Do App

A responsive To-Do application built with React, JavaScript, and Vite.

## Features
- Add tasks and validate empty input.
- Mark tasks completed or pending.
- Live total, completed, and pending counts.
- Completion progress percentage.
- Search and filter tasks.
- Edit and delete individual tasks.
- Clear completed tasks or clear all (confirmation included).
- Automatically save tasks in browser localStorage.
- Responsive desktop and mobile design.

## Run in VS Code
Requirements: Node.js 18+ and npm.

```bash
npm install
npm run dev
```

Open the local URL shown in the terminal (normally http://localhost:5173).

## Production build
```bash
npm run build
```

## Project structure
```text
Day6/
├── index.html
├── package.json
├── README.md
├── .gitignore
└── src/
    ├── App.jsx
    ├── main.jsx
    └── styles.css
```

Tasks are stored in the current browser using localStorage; this version does not use a backend/database.
