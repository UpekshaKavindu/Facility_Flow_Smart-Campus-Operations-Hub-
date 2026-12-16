/* eslint-disable react-refresh/only-export-components */
/* eslint-disable react-hooks/set-state-in-effect */
/* eslint-disable react-hooks/immutability */
/* eslint-disable no-unused-vars */
import React, { createContext, useState, useContext, useEffect } from 'react';
import api from '../api/axiosConfig';
import toast from 'react-hot-toast';

const AuthContext = createContext();

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [token, setToken] = useState(localStorage.getItem('token') || null);

  useEffect(() => {
    if (token) {
      fetchUser();
    } else {
      setLoading(false);
    }
  }, [token]);

  const fetchUser = async () => {
    try {
      const response = await api.get('/users/me');
      setUser(response.data);
    } catch (error) {
      localStorage.removeItem('token');
      setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  };

  const login = async (email, password) => {
    try {
      const response = await api.post('/users/login', { email, password });
      const newToken = response.data;
      localStorage.setItem('token', newToken);
      setToken(newToken);
      await fetchUser();
      toast.success('Login successful!');
      return true;
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'login failed';

      toast.error(message);
      return false;
    }
  };

  const register = async (userData) => {
    try {
      await api.post('/users/register', userData);
      toast.success('Registration successful! Please login.');
      return true;
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Registration failed';

      toast.error(message);
      return false;
    }
  };

  const logout = () => {
    localStorage.removeItem('token');
    setToken(null);
    setUser(null);
    toast.success('Logged out');
  };

  const hasRole = (role) => {
    if (!user) return false;
    return user.roles === role || user.roles === 'ROLE_ADMIN'; // ADMIN has all access
  };

  const value = {
    user,
    loading,
    token,
    login,
    register,
    logout,
    hasRole,
    isAuthenticated: !!user,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => useContext(AuthContext);