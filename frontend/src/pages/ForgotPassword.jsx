import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, ArrowLeft, KeyRound, Mail } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import { api } from '../services/api';

export default function ForgotPassword() {
  const [step, setStep] = useState(0);
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [token, setToken] = useState('');

  const submit = async e => {
    e.preventDefault();
    setError('');

    if (step === 2 && password !== confirm) {
      setError('Your passwords don’t match.');
      return;
    }

    setBusy(true);
    try {
      if (step === 0) {
        await api.requestPasswordReset(email);
      } else if (step === 1) {
        const res = await api.verifyResetCode(email, code);
        setToken(res?.token || '');
      } else if (step === 2) {
        await api.resetPassword(token, password);
      }
      setStep(s => s + 1);
    } catch (err) {
      setError(err?.message || 'This request could not be completed. Please try again.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout>
      {step === 3 ? (
        <>
          <CheckCircle2 size={42} className="text-green-600 mb-5" />
          <h2>You’re all set.</h2>
          <p className="auth-subtitle">Your password has been updated successfully.</p>
          <Link className="primary-button w-full" to="/login">
            Back to login
          </Link>
        </>
      ) : (
        <>
          <span className="text-primary block mb-5">
            {step === 0 ? <Mail size={30} /> : <KeyRound size={30} />}
          </span>
          <h2>{['Forgot your password?', 'Check your inbox', 'Set a new password'][step]}</h2>
          <p className="auth-subtitle">
            {[
              'Enter your registered email to receive a verification code.',
              'Enter the 6-digit verification code sent to your email.',
              'Choose a new password with at least 8 characters.',
            ][step]}
          </p>

          <form className="premium-form" onSubmit={submit}>
            {error && <p className="form-error" role="alert">{error}</p>}

            {step === 0 ? (
              <label>
                Email address
                <input
                  type="email"
                  required
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  autoComplete="email"
                  placeholder="you@example.com"
                />
              </label>
            ) : step === 1 ? (
              <label>
                Verification code
                <input
                  required
                  inputMode="numeric"
                  pattern="[0-9]{6}"
                  maxLength={6}
                  value={code}
                  onChange={e => setCode(e.target.value)}
                  autoComplete="one-time-code"
                  placeholder="000000"
                />
              </label>
            ) : (
              <>
                <label>
                  New password
                  <input
                    type="password"
                    required
                    minLength={8}
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    autoComplete="new-password"
                  />
                </label>
                <label>
                  Confirm password
                  <input
                    type="password"
                    required
                    minLength={8}
                    value={confirm}
                    onChange={e => setConfirm(e.target.value)}
                    autoComplete="new-password"
                  />
                </label>
              </>
            )}

            <button className="primary-button" disabled={busy}>
              {busy ? 'Please wait…' : ['Continue', 'Verify code', 'Reset password'][step]}
            </button>
          </form>

          <Link className="text-link mt-6" to="/login">
            <ArrowLeft size={13} /> Back to login
          </Link>
        </>
      )}
    </AuthLayout>
  );
}
