import { Fragment } from 'react';
import { Link } from 'react-router-dom';
import { useNotifications } from '../../context/NotificationContext';
import { BellIcon } from '@heroicons/react/24/outline';
import { Menu, Transition } from '@headlessui/react';

const NotificationBell = ({ variant = 'light' }) => {
  const { notifications, unreadCount, markAsRead } = useNotifications();
  const isDark = variant === 'dark';

  const formatDate = (date) =>
    new Date(date).toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });

  return (
    <Menu as="div" className="relative">
      {({ open }) => (
        <>
          <Menu.Button
            className="relative rounded-lg p-2 transition-colors duration-150"
            style={{ background: open ? (isDark ? 'rgba(255,255,255,0.08)' : 'var(--color-bg)') : 'transparent' }}
          >
            <BellIcon className="h-5 w-5" style={{ color: isDark ? 'var(--sidebar-ink-muted)' : 'var(--color-ink-muted)' }} />
            {unreadCount > 0 && (
              <span
                className="absolute -right-0.5 -top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full px-1 text-[10px] font-bold text-white"
                style={{ background: 'var(--color-danger)' }}
              >
                {unreadCount}
              </span>
            )}
          </Menu.Button>
          <Transition
            show={open}
            as={Fragment}
            enter="transition ease-out duration-100"
            enterFrom="transform opacity-0 scale-95"
            enterTo="transform opacity-100 scale-100"
            leave="transition ease-in duration-75"
            leaveFrom="transform opacity-100 scale-100"
            leaveTo="transform opacity-0 scale-95"
          >
            <Menu.Items
              className="absolute right-0 z-50 mt-2 max-h-96 w-80 overflow-y-auto rounded-lg py-2 focus:outline-none"
              style={{ background: 'var(--color-surface)', border: '1px solid var(--color-border)', boxShadow: 'var(--shadow-lg)' }}
            >
              <div className="flex items-center justify-between px-4 py-2" style={{ borderBottom: '1px solid var(--color-border)' }}>
                <h3 className="text-sm font-semibold">Notifications</h3>
                <Link to="/notifications" className="text-xs font-medium" style={{ color: 'var(--color-primary)' }}>
                  View all
                </Link>
              </div>
              {notifications.length === 0 ? (
                <div className="px-4 py-8 text-center text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                  No notifications yet
                </div>
              ) : (
                notifications.slice(0, 5).map((n) => (
                  <Menu.Item key={n.id}>
                    {({ active }) => (
                      <div
                        className="cursor-pointer px-4 py-3"
                        style={{
                          background: active ? 'var(--color-bg)' : 'transparent',
                          borderLeft: !n.read ? '3px solid var(--color-primary)' : '3px solid transparent',
                        }}
                        onClick={() => markAsRead(n.id)}
                      >
                        <p className="text-sm">{n.message}</p>
                        <p className="mt-1 text-xs" style={{ color: 'var(--color-ink-faint)' }}>
                          {formatDate(n.createdAt)}
                        </p>
                      </div>
                    )}
                  </Menu.Item>
                ))
              )}
            </Menu.Items>
          </Transition>
        </>
      )}
    </Menu>
  );
};

export default NotificationBell;