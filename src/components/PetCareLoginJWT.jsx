import React, { useState } from 'react';

export default function PetCareLoginJWT({ onLoginSuccess }) {
  const [showPassword, setShowPassword] = useState(false);
  const [showSignUp, setShowSignUp] = useState(false);
  const [loginForm, setLoginForm] = useState({
    username: '',
    password: ''
  });
  const [signUpForm, setSignUpForm] = useState({
    firstname: '',
    lastname: '',
    username: '',
    password: ''
  });
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  const API_BASE_URL = 'http://localhost:8080/api/auth'; // ✅ NEW JWT endpoint

  const handleSignUp = async () => {
    setError('');
    setSuccessMessage('');
    
    if (!signUpForm.firstname || !signUpForm.lastname || !signUpForm.username || !signUpForm.password) {
      setError('Please fill in all fields');
      return;
    }

    if (signUpForm.password.length < 6) {
      setError('Password must be at least 6 characters');
      return;
    }

    setIsLoading(true);

    try {
      const response = await fetch(`${API_BASE_URL}/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(signUpForm)
      });

      const data = await response.json();

      if (response.ok && data.status === 'success') {
        setSuccessMessage(`Account created successfully! You can now login with username: ${signUpForm.username}`);
        setSignUpForm({ firstname: '', lastname: '', username: '', password: '' });
        
        setTimeout(() => {
          setShowSignUp(false);
          setSuccessMessage('');
          setLoginForm({ username: signUpForm.username, password: '' });
        }, 2000);
      } else {
        setError(data.message || 'Sign up failed. Please try again.');
      }
    } catch (err) {
      console.error('Sign up error:', err);
      setError('Unable to connect to server. Please check if the backend is running on port 8080.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleLogin = async () => {
    setError('');
    setSuccessMessage('');
    
    if (!loginForm.username || !loginForm.password) {
      setError('Please enter both username and password');
      return;
    }

    setIsLoading(true);

    try {
      const response = await fetch(`${API_BASE_URL}/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          username: loginForm.username,
          password: loginForm.password
        })
      });

      const data = await response.json();

      if (response.ok && data.token) {
        // ✅ Store JWT token in localStorage
        localStorage.setItem('jwtToken', data.token);
        localStorage.setItem('username', data.username);
        localStorage.setItem('tokenExpiry', Date.now() + data.expiresIn);
        
        console.log('✅ JWT Login successful');
        
        // Call the success handler
        onLoginSuccess(data.username);
        
        setLoginForm({ username: '', password: '' });
      } else {
        setError(data.message || 'Login failed. Please try again.');
      }
    } catch (err) {
      console.error('Login error:', err);
      setError('Unable to connect to server. Please check if the backend is running on port 8080.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleKeyPress = (e, action) => {
    if (e.key === 'Enter') {
      action();
    }
  };

  // ... rest of the component stays the same as PetCareLogin.jsx
  // Just copy the return JSX from your existing PetCareLogin component
};
