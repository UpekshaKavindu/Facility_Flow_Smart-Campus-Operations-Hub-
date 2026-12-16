/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable react-refresh/only-export-components */
/* eslint-disable react-hooks/set-state-in-effect */
/* eslint-disable no-unused-vars */
import React, { createContext, useState, useContext, useEffect } from 'react';
import api from '../api/axiosConfig';
import { useAuth } from './AuthContext';
import { extractList } from '../api/extractList';
import toast from "react-hot-toast";

const NotificationContext = createContext();

export const NotificationProvider = ({ children }) => {
  const { isAuthenticated } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(false);

  const fetchNotifications = async () => {
    if (!isAuthenticated) return;
    setLoading(true);
    try {
      const response = await api.get('/notifications');
      const list = extractList(response.data);
      setNotifications(list);
      // backend field එකේ නම "read" (boolean) — "isRead" නෙවෙයි
      const unread = list.filter(n => !n.read).length;
      setUnreadCount(unread);
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to fetch notification';

      toast.error(message);
      console.error('Failed to fetch notifications');
    } finally {
      setLoading(false);
    }
  };

  const markAsRead = async (id) => {
    try {
      await api.put(`/notifications/${id}/read`);
      setNotifications(prev =>
        prev.map(n => (n.id === id ? { ...n, read: true } : n))
      );
      setUnreadCount(prev => Math.max(0, prev - 1));
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to mark as read';

      toast.error(message);
      console.error('Failed to mark as read');
    }
  };

  useEffect(() => {
    if (isAuthenticated) {
      fetchNotifications();
      const interval = setInterval(fetchNotifications, 30000);
      return () => clearInterval(interval);
    }
  }, [isAuthenticated]);

  const value = { notifications, unreadCount, loading, fetchNotifications, markAsRead };

  return <NotificationContext.Provider value={value}>{children}</NotificationContext.Provider>;
};

export const useNotifications = () => useContext(NotificationContext);