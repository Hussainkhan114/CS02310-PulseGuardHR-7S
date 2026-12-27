import { initializeApp } from "https://www.gstatic.com/firebasejs/10.12.2/firebase-app.js";
import { getAuth, signInWithEmailAndPassword, onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/10.12.2/firebase-auth.js";
import { getFirestore, collection, getDocs, addDoc, onSnapshot, query, orderBy, serverTimestamp } from "https://www.gstatic.com/firebasejs/10.12.2/firebase-firestore.js";

const firebaseConfig = {
  apiKey: "AIzaSyAmohp6Akf8BJ6OShswWZX1_ui_pVabLHI",
  authDomain: "pulseguardhr.firebaseapp.com",
  projectId: "pulseguardhr",
  storageBucket: "pulseguardhr.firebasestorage.app",
  messagingSenderId: "582210614058",
  appId: "1:582210614058:web:da982ed2fd26aacfb16453",
  measurementId: "G-W4EE1TSEPP"
};

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

export { auth, db, signInWithEmailAndPassword, onAuthStateChanged, signOut, collection, getDocs, addDoc, onSnapshot, query, orderBy, serverTimestamp };