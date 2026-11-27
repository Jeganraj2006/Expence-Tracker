import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { today } from '../format.js';

export default function TransactionForm({ editing, categories, onSaved, onCancel }) {
  const empty = { type: 'EXPENSE', amount: '', description: '', date: today(), categoryId: '' };
  const [form, setForm] = useState(empty);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setForm(editing
      ? { type: editing.type, amount: editing.amount, description: editing.description || '', date: editing.date, categoryId: editing.categoryId }
      : empty);
    setError('');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [editing]);

  const options = categories.filter((c) => c.type === form.type);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const body = { ...form, amount: Number(form.amount), categoryId: Number(form.categoryId) };
      if (editing) await api.updateTransaction(editing.id, body);
      else await api.createTransaction(body);
      setForm({ ...empty, type: form.type, date: form.date });
      onSaved();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="card form-grid" onSubmit={submit}>
      <h3>{editing ? 'Edit transaction' : 'Add transaction'}</h3>
      <label>Type
        <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value, categoryId: '' })}>
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
        </select>
      </label>
      <label>Amount (₹)<input type="number" min="0.01" step="0.01" value={form.amount} onChange={set('amount')} required /></label>
      <label>Category
        <select value={form.categoryId} onChange={set('categoryId')} required>
          <option value="">Select…</option>
          {options.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <label>Date<input type="date" value={form.date} onChange={set('date')} required /></label>
      <label className="wide">Description<input value={form.description} onChange={set('description')} maxLength={255} placeholder="Optional" /></label>
      {error && <div className="error wide">{error}</div>}
      <div className="wide row">
        <button className="btn primary" disabled={busy}>{editing ? 'Update' : 'Add'}</button>
        {editing && <button type="button" className="btn ghost" onClick={onCancel}>Cancel</button>}
      </div>
    </form>
  );
}
