import { Fragment } from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import NotificationBell from './NotificationBell';
import { Menu, Transition } from '@headlessui/react';
import {
  UserCircleIcon,
  ArrowRightOnRectangleIcon,
  HomeIcon,
  CalendarIcon,
  TicketIcon,
  ClipboardDocumentListIcon,
  Cog6ToothIcon,
} from '@heroicons/react/24/outline';

const Navbar = () => {
  const { user, logout, hasRole } = useAuth();

 const navigation = [
    { name: 'Dashboard', href: '/dashboard', icon: HomeIcon },
    { name: 'Bookings', href: '/my-bookings', icon: CalendarIcon },
    { name: 'Tickets', href: '/my-tickets', icon: TicketIcon },
    { name: 'Resources', href: '/resources', icon: ClipboardDocumentListIcon },
  ];

  if (hasRole('ROLE_ADMIN')) {
    navigation.push({ name: 'Resource Admin', href: '/admin/resources', icon: Cog6ToothIcon });
    navigation.push({ name: 'Booking Requests', href: '/admin/bookings', icon: CalendarIcon });
    navigation.push({ name: 'All Tickets', href: '/admin/tickets', icon: TicketIcon });
  } else if (hasRole('ROLE_TECHNICIAN')) {
    navigation.push({ name: 'Assigned Tickets', href: '/admin/tickets', icon: TicketIcon });
  }
  return (
    <>
      {/* Desktop sidebar */}
      <aside
        className="sticky top-0 hidden h-screen md:flex md:w-64 md:shrink-0 md:flex-col"
        style={{ background: 'var(--sidebar-bg)', borderRight: '1px solid var(--sidebar-border)' }}
      >
        <div className="flex items-center gap-2.5 px-6 py-6">
          <span className="text-2xl">🏛️</span>
          <span className="text-lg font-bold" style={{ fontFamily: 'var(--font-display)', color: 'var(--sidebar-ink)' }}>
            Smart Campus
          </span>
        </div>

        <nav className="flex-1 space-y-1 px-3">
          {navigation.map((item) => (
            <NavLink
              key={item.name}
              to={item.href}
              className="flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors duration-150"
              style={({ isActive }) => ({
                background: isActive ? 'var(--sidebar-active)' : 'transparent',
                color: isActive ? 'var(--sidebar-ink)' : 'var(--sidebar-ink-muted)',
              })}
            >
              <item.icon className="h-5 w-5 shrink-0" />
              {item.name}
            </NavLink>
          ))}
        </nav>

        <div className="flex items-center justify-between px-6 pb-2">
          <span
            className="text-xs font-semibold uppercase tracking-wider"
            style={{ color: 'var(--sidebar-ink-muted)' }}
          >
            Alerts
          </span>
          <NotificationBell variant="dark" />
        </div>

        <div
          className="mx-3 mb-4 mt-2 flex items-center gap-3 rounded-lg px-3 py-3"
          style={{ background: 'var(--sidebar-bg-raised)', border: '1px solid var(--sidebar-border)' }}
        >
          <UserCircleIcon className="h-8 w-8 shrink-0" style={{ color: 'var(--sidebar-ink-muted)' }} />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium" style={{ color: 'var(--sidebar-ink)' }}>
              {user?.name || user?.email}
            </p>
          </div>
          <button
            onClick={logout}
            className="shrink-0 rounded-md p-1.5 transition-colors duration-150 hover:bg-white/10"
            title="Logout"
          >
            <ArrowRightOnRectangleIcon className="h-4 w-4" style={{ color: 'var(--sidebar-ink-muted)' }} />
          </button>
        </div>
      </aside>

      {/* Mobile top bar */}
      <header
        className="sticky top-0 z-40 flex items-center justify-between px-4 py-3 md:hidden"
        style={{ background: 'var(--sidebar-bg)', borderBottom: '1px solid var(--sidebar-border)' }}
      >
        <div className="flex items-center gap-2">
          <span className="text-xl">🏛️</span>
          <span className="text-base font-bold" style={{ fontFamily: 'var(--font-display)', color: 'var(--sidebar-ink)' }}>
            Smart Campus
          </span>
        </div>
        <div className="flex items-center gap-1">
          <NotificationBell variant="dark" />
          <Menu as="div" className="relative">
            <Menu.Button className="flex items-center rounded-lg p-1.5 transition-colors duration-150 hover:bg-white/10">
              <UserCircleIcon className="h-7 w-7" style={{ color: 'var(--sidebar-ink-muted)' }} />
            </Menu.Button>
            <Transition
              as={Fragment}
              enter="transition ease-out duration-100"
              enterFrom="transform opacity-0 scale-95"
              enterTo="transform opacity-100 scale-100"
              leave="transition ease-in duration-75"
              leaveFrom="transform opacity-100 scale-100"
              leaveTo="transform opacity-0 scale-95"
            >
              <Menu.Items
                className="absolute right-0 mt-2 w-44 rounded-lg py-1 focus:outline-none"
                style={{ background: 'var(--color-surface)', border: '1px solid var(--color-border)', boxShadow: 'var(--shadow-lg)' }}
              >
                <Menu.Item>
                  {({ active }) => (
                    <button
                      onClick={logout}
                      className="flex w-full items-center gap-2 px-4 py-2 text-sm font-medium"
                      style={{ background: active ? 'var(--color-bg)' : 'transparent', color: 'var(--color-danger)' }}
                    >
                      <ArrowRightOnRectangleIcon className="h-4 w-4" />
                      Logout
                    </button>
                  )}
                </Menu.Item>
              </Menu.Items>
            </Transition>
          </Menu>
        </div>
      </header>

      {/* Mobile bottom tab bar */}
      <nav
        className="fixed bottom-0 left-0 right-0 z-40 flex justify-around py-2 md:hidden"
        style={{ background: 'var(--sidebar-bg)', borderTop: '1px solid var(--sidebar-border)' }}
      >
        {navigation.map((item) => (
          <NavLink
            key={item.name}
            to={item.href}
            className="flex flex-col items-center gap-0.5 px-2 py-1 text-[11px] font-medium"
            style={({ isActive }) => ({ color: isActive ? 'var(--sidebar-ink)' : 'var(--sidebar-ink-muted)' })}
          >
            <item.icon className="h-5 w-5" />
            {item.name}
          </NavLink>
        ))}
      </nav>
    </>
  );
};

export default Navbar;