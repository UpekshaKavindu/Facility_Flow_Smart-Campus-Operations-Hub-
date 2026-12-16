import { useState, useEffect } from 'react';
import api from '../api/axiosConfig';
import { extractList } from '../api/extractList';
import { useAuth } from '../context/AuthContext';

const sameId = (a, b) => String(a) === String(b);

// Loads users and resources so the UI can show names while the API keeps using IDs.
const useNames = () => {
    const { user } = useAuth();
    const [users, setUsers] = useState([]);
    const [resources, setResources] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const load = async () => {
            // allSettled: if one request fails, the other names still show
            const [usersRes, resourcesRes] = await Promise.allSettled([
                api.get('/users/directory'),
                api.get('/resources', { params: { size: 1000 } }),
            ]);
            if (usersRes.status === 'fulfilled') setUsers(extractList(usersRes.value.data));
            if (resourcesRes.status === 'fulfilled') setResources(extractList(resourcesRes.value.data));
            setLoading(false);
        };
        load();
    }, []);

    const userName = (id) => {
        if (!id) return '';
        const found = users.find((u) => sameId(u.id, id));
        if (found) return found.name;
        if (user && sameId(user.id, id)) return user.name || user.email;
        return loading ? 'Loading…' : 'Unknown user';
    };

    const resourceName = (id) => {
        if (!id) return '';
        const found = resources.find((r) => sameId(r.id, id));
        if (found) return found.name;
        return loading ? 'Loading…' : 'Unknown resource';
    };

    const technicians = users
        .filter((u) => u.roles === 'ROLE_TECHNICIAN')
        .sort((a, b) => String(a.name).localeCompare(String(b.name)));

    return { userName, resourceName, resources, technicians, loading };
};

export default useNames;