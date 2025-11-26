const API_BASE_URL = 'http://localhost:8080/api/auth';

class AuthService {
  async login(username, password) {
    try {
      const response = await fetch(`${API_BASE_URL}/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ username, password }),
      });

      const data = await response.json();

      if (response.ok && data.token) {
        localStorage.setItem('jwtToken', data.token);
        localStorage.setItem('username', data.username);
        localStorage.setItem('tokenExpiry', Date.now() + data.expiresIn);
        
        console.log('✅ JWT Login successful:', data.username);
        return { success: true, data };
      } else {
        console.error('❌ Login failed:', data.message);
        return { success: false, message: data.message || 'Login failed' };
      }
    } catch (error) {
      console.error('❌ Network error:', error);
      return { success: false, message: 'Unable to connect to server' };
    }
  }

  async register(firstname, lastname, username, password) {
    try {
      const response = await fetch(`${API_BASE_URL}/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ firstname, lastname, username, password }),
      });

      const data = await response.json();

      if (response.ok && data.status === 'success') {
        console.log('✅ Registration successful');
        return { success: true, data };
      } else {
        return { success: false, message: data.message || 'Registration failed' };
      }
    } catch (error) {
      return { success: false, message: 'Unable to connect to server' };
    }
  }

  logout() {
    localStorage.removeItem('jwtToken');
    localStorage.removeItem('username');
    localStorage.removeItem('tokenExpiry');
    localStorage.removeItem('isAuthenticated');
    console.log('✅ Logged out');
  }

  getToken() {
    const token = localStorage.getItem('jwtToken');
    const expiry = localStorage.getItem('tokenExpiry');
    
    if (!token || !expiry) {
      return null;
    }

    if (Date.now() > parseInt(expiry)) {
      console.log('⚠️ Token expired, logging out');
      this.logout();
      return null;
    }

    return token;
  }

  getCurrentUser() {
    return localStorage.getItem('username');
  }

  isLoggedIn() {
    const token = this.getToken();
    return token !== null;
  }

  getAuthHeader() {
    const token = this.getToken();
    if (token) {
      return { 'Authorization': `Bearer ${token}` };
    }
    return {};
  }

  async authenticatedFetch(url, options = {}) {
    const headers = {
      'Content-Type': 'application/json',
      ...this.getAuthHeader(),
      ...options.headers,
    };

    try {
      const response = await fetch(url, {
        ...options,
        headers,
      });

      if (response.status === 401) {
        console.error('❌ Unauthorized - logging out');
        this.logout();
        window.location.reload();
      }

      return response;
    } catch (error) {
      console.error('❌ API call failed:', error);
      throw error;
    }
  }
}

export default new AuthService();