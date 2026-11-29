import React from "react";
import { BrowserRouter as Router, Route, Routes } from "react-router-dom";
import Login from "./components/Login";
import Register from "./components/Register";
import AuthRedirect from "./components/AuthRedirect";
import Navbar from "./components/Navbar";
import Account from "./components/Account";
import AdminHome from "./components/AdminHome";
import Home from "./components/Home";
import ForgotPassword from "./components/ForgotPassword";
import ResetPassword from "./components/ResetPassword";
import Repairs from "./components/Repairs";
import Announcements from "./components/Announcements";
import Kitchen from "./components/Kitchen";
import Sos from "./components/Sos";
import Inspections from "./components/Inspections";
import Discipline from "./components/Discipline";
import Rules from "./components/Rules";
import DormMap from "./components/DormMap";
import Visitors from "./components/Visitors";
import Stats from "./components/Stats";


function App() {
    return (
        <Router>
            <Navbar />
            <Routes>
                <Route path="/" element={<AuthRedirect />} />
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />
                <Route path="/forgot-password" element={<ForgotPassword />} />
                <Route path="/reset-password" element={<ResetPassword />} />
                <Route path="/account" element={<Account />} />
                <Route path="/admin" element={<AdminHome />} />
                <Route path="/attendance" element={<AdminHome view="attendance" />} />
                <Route path="/home" element={<Home />} />
                <Route path="/repairs" element={<Repairs />} />
                <Route path="/announcements" element={<Announcements />} />
                <Route path="/kitchen" element={<Kitchen />} />
                <Route path="/sos" element={<Sos />} />
                <Route path="/inspections" element={<Inspections />} />
                <Route path="/discipline" element={<Discipline />} />
                <Route path="/rules" element={<Rules />} />
                <Route path="/map" element={<DormMap />} />
                <Route path="/visitors" element={<Visitors />} />
                <Route path="/stats" element={<Stats />} />
            </Routes>
        </Router>
    );
}

export default App;
