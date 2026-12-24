import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import Icon from '../../components/Icon.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';

/** Seconds left until the given time, ticking once a second. */
function useCountdown(until) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (!until) return undefined;
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, [until]);
  if (!until) return 0;
  return Math.max(0, Math.ceil((new Date(until).getTime() - now) / 1000));
}

export default function VerifyMobilePage() {
  const { api } = useAuth();
  const { state } = useLocation();
  const status = useApiData('/api/farmer/mobile-verification');
  const [current, setCurrent] = useState(null);
  const [code, setCode] = useState('');
  const [codeError, setCodeError] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [sentMessage, setSentMessage] = useState(null);

  const info = current ?? status.data;
  const resendIn = useCountdown(info?.resendAvailableAt);
  const codeSent = Boolean(info?.codeValidUntil) && new Date(info.codeValidUntil) > new Date();

  if (status.loading) return <Loading />;
  if (status.error) return <ErrorMessage error={status.error} onRetry={status.reload} />;

  const send = async () => {
    setBusy(true);
    setError(null);
    setSentMessage(null);
    try {
      const next = await api.post('/api/farmer/mobile-verification/send');
      setCurrent(next);
      setSentMessage(`We sent a 6-digit code to ${next.maskedMobile}.`);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };

  const verify = async (event) => {
    event.preventDefault();
    if (!/^\d{6}$/.test(code.trim())) {
      setCodeError('Enter the 6-digit code.');
      return;
    }
    setBusy(true);
    setError(null);
    setCodeError(null);
    try {
      setCurrent(await api.post('/api/farmer/mobile-verification/verify', { code: code.trim() }));
      setCode('');
    } catch (e) {
      if (e.fieldErrors?.length) setCodeError(e.fieldErrors[0].message);
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  if (info.verified) {
    return (
      <>
        <h1>Verify mobile number</h1>
        <section className="panel verify">
          <span className="verify__icon verify__icon--done" aria-hidden="true">
            <Icon name="check" size={28} />
          </span>
          <h2>Your mobile number is verified</h2>
          <p className="muted">
            {info.maskedMobile} was verified
            {info.verifiedAt ? ` on ${new Date(info.verifiedAt).toLocaleDateString('en-IN', { dateStyle: 'medium' })}` : ''}.
            The next step is to add your land record in <strong>Land and crops</strong>.
          </p>
        </section>
      </>
    );
  }

  return (
    <>
      <h1>Verify mobile number</h1>
      {state?.registered && <Success>Your account is ready. Verify your mobile number to start booking.</Success>}
      <section className="panel verify">
        <span className="verify__icon" aria-hidden="true">
          <Icon name="phone" size={28} />
        </span>
        <h2>Confirm {info.maskedMobile} is yours</h2>
        <p className="muted">
          You need a verified mobile number before you can book a slot. We'll send a one-time code by SMS. It is valid
          for a few minutes.
        </p>

        {!codeSent ? (
          <button type="button" className="button" onClick={send} disabled={busy || resendIn > 0}>
            {resendIn > 0 ? `Send code in ${resendIn}s` : busy ? 'Sending…' : 'Send code'}
          </button>
        ) : (
          <form onSubmit={verify} noValidate className="verify__form">
            <FormField
              label="6-digit code"
              name="code"
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={6}
              value={code}
              onChange={(e) => {
                setCode(e.target.value.replace(/\D/g, ''));
                setCodeError(null);
              }}
              error={codeError}
              className="otp-input"
            />
            <div className="actions">
              <button type="submit" className="button" disabled={busy}>
                {busy ? 'Checking…' : 'Verify'}
              </button>
              <button type="button" className="button button--secondary" onClick={send} disabled={busy || resendIn > 0}>
                {resendIn > 0 ? `Resend in ${resendIn}s` : 'Resend code'}
              </button>
            </div>
          </form>
        )}
        <Success>{sentMessage}</Success>
        {info.devCode && (
          <p className="state state--info">
            Test mode: the code is <strong className="reference">{info.devCode}</strong>. Real SMS sending is not set up
            yet, so it's shown here and in the server log.
          </p>
        )}
        <ErrorMessage error={error} />
      </section>
    </>
  );
}
