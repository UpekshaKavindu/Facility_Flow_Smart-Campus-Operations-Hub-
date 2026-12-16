/* eslint-disable no-unused-vars */
import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import api from '../api/axiosConfig';
import { Link } from 'react-router-dom';
import {
  CalendarIcon,
  TicketIcon,
  ClipboardDocumentListIcon,
  ArrowUpRightIcon,
  PlusIcon,
} from '@heroicons/react/24/outline';
import { extractList } from '../api/extractList';
import toast from "react-hot-toast";

const getGreeting = () => {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 18) return 'Good afternoon';
  return 'Good evening';
};

const Dashboard = () => {
  const { user, hasRole } = useAuth();
  const [counts, setCounts] = useState({ bookings: 0, tickets: 0, resources: 0 });

  useEffect(() => {
    const loadCounts = async () => {
      try {
        const [bookingsRes, ticketsRes, resourcesRes] = await Promise.all([
          api.get('/bookings/my'),
          api.get('/tickets/my'),
          api.get('/resources'),
        ]);
        setCounts({
          bookings: extractList(bookingsRes.data).length,
          tickets: extractList(ticketsRes.data).length,
          resources: extractList(resourcesRes.data).length,
        });
      } catch (error) {
        const message =
            error.response?.data?.message ||
            error.response?.data ||
            'Failed to load dashboard stats';

        toast.error(message);
      }
    };
    loadCounts();
  }, []);

  const stats = [
    {
      name: 'My Bookings', value: String(counts.bookings), icon: CalendarIcon, href: '/my-bookings',
      rail: 'var(--color-primary)', iconBg: 'var(--color-primary-soft)', iconColor: 'var(--color-primary-ink)',
    },
    {
      name: 'My Tickets', value: String(counts.tickets), icon: TicketIcon, href: '/my-tickets',
      rail: 'var(--color-warning)', iconBg: 'var(--color-warning-soft)', iconColor: 'var(--color-warning)',
    },
    {
      name: 'Resources', value: String(counts.resources), icon: ClipboardDocumentListIcon, href: '/resources',
      rail: 'var(--color-success)', iconBg: 'var(--color-success-soft)', iconColor: 'var(--color-success)',
    },
  ];

  const quickActions = [
    { to: '/my-bookings/new', icon: CalendarIcon, title: 'Book a resource', desc: 'Reserve a room or piece of equipment', show: true },
    { to: '/tickets/new', icon: TicketIcon, title: 'Report an issue', desc: 'File a maintenance ticket', show: true },
    { to: '/admin/resources/new', icon: ClipboardDocumentListIcon, title: 'Add a resource', desc: 'Register a new facility', show: hasRole('ROLE_ADMIN') },
  ];

  return (
    <div className="mx-auto w-full max-w-6xl px-4 py-10 sm:px-6 lg:px-10">
      <div className="mb-10 flex flex-col gap-1">
        <span className="data-mono" style={{ color: 'var(--color-ink-faint)', textTransform: 'uppercase', fontSize: '0.72rem', letterSpacing: '0.08em' }}>
          {new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
        </span>
        <h1 className="text-3xl font-bold sm:text-4xl">
          {getGreeting()}, {user?.name || 'there'}
        </h1>
        <p style={{ color: 'var(--color-ink-muted)' }}>Here's what's happening across campus today.</p>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {stats.map((stat) => (
          <Link key={stat.name} to={stat.href} className="card card-interactive status-rail group flex flex-col justify-between" style={{ '--rail-color': stat.rail }}>
            <div className="flex items-start justify-between">
              <div className="flex h-11 w-11 items-center justify-center rounded-lg" style={{ background: stat.iconBg }}>
                <stat.icon className="h-5 w-5" style={{ color: stat.iconColor }} />
              </div>
              <ArrowUpRightIcon className="h-4 w-4 opacity-0 transition-all duration-200 group-hover:opacity-100 group-hover:translate-x-0.5 group-hover:-translate-y-0.5" style={{ color: 'var(--color-ink-faint)' }} />
            </div>
            <div className="mt-6">
              <p className="text-3xl font-bold tracking-tight">{stat.value}</p>
              <p className="mt-1 text-sm font-medium" style={{ color: 'var(--color-ink-muted)' }}>{stat.name}</p>
            </div>
          </Link>
        ))}
      </div>

      <div className="mt-12">
        <h2 className="mb-4 text-lg font-semibold">Quick actions</h2>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {quickActions.filter((a) => a.show).map((action) => (
            <Link key={action.title} to={action.to} className="card card-interactive group flex items-center gap-4">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg" style={{ background: 'var(--color-primary-soft)' }}>
                <action.icon className="h-5 w-5" style={{ color: 'var(--color-primary-ink)' }} />
              </div>
              <div className="min-w-0">
                <p className="font-semibold">{action.title}</p>
                <p className="truncate text-sm" style={{ color: 'var(--color-ink-muted)' }}>{action.desc}</p>
              </div>
              <PlusIcon className="ml-auto h-4 w-4 shrink-0 opacity-0 transition-opacity duration-150 group-hover:opacity-100" style={{ color: 'var(--color-primary)' }} />
            </Link>
          ))}
        </div>
      </div>
    </div>
  );
};

export default Dashboard;