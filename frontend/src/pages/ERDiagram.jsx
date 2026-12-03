import { motion } from 'framer-motion';
import { Key, Link as LinkIcon } from 'lucide-react';
import Navbar from '../components/Navbar.jsx';
import Footer from '../components/Footer.jsx';

const entities = [
  {
    name: 'USER',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'name', type: '' },
      { name: 'email', type: 'UK' },
      { name: 'phone', type: '' },
      { name: 'password', type: '' },
      { name: 'role', type: '' },
      { name: 'status', type: '' },
      { name: 'token_version', type: '' },
      { name: 'created_at', type: '' },
    ],
  },
  {
    name: 'PROPERTY',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'title', type: '' },
      { name: 'type', type: '' },
      { name: 'city', type: '' },
      { name: 'state', type: '' },
      { name: 'pin', type: '' },
      { name: 'location', type: '' },
      { name: 'rent_monthly', type: '' },
      { name: 'sale_price', type: '' },
      { name: 'listing_for', type: '' },
      { name: 'bedrooms', type: '' },
      { name: 'bathrooms', type: '' },
      { name: 'area_sqft', type: '' },
      { name: 'furnishing', type: '' },
      { name: 'deposit', type: '' },
      { name: 'maintenance', type: '' },
      { name: 'image_url', type: '' },
      { name: 'latitude', type: '' },
      { name: 'longitude', type: '' },
      { name: 'description', type: '' },
      { name: 'status', type: '' },
      { name: 'verified', type: '' },
      { name: 'rejection_reason', type: '' },
      { name: 'owner_id → USER', type: 'FK' },
    ],
  },
  {
    name: 'PROPERTY_FACILITY',
    fields: [
      { name: 'property_id → PROPERTY', type: 'PK, FK' },
      { name: 'facility', type: 'PK' },
    ],
  },
  {
    name: 'PROPERTY_CUSTOM_FIELD',
    fields: [
      { name: 'property_id → PROPERTY', type: 'PK, FK' },
      { name: 'field_name', type: 'PK' },
      { name: 'field_value', type: '' },
    ],
  },
  {
    name: 'PROPERTY_IMAGE',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'property_id → PROPERTY', type: 'FK' },
      { name: 'image_url', type: '' },
    ],
  },
  {
    name: 'UNIVERSITY',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'name', type: '' },
      { name: 'city', type: '' },
      { name: 'state', type: '' },
      { name: 'latitude', type: '' },
      { name: 'longitude', type: '' },
    ],
  },
  {
    name: 'STUDENT_ACCOMMODATION',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'name', type: '' },
      { name: 'type', type: '' },
      { name: 'university_id → UNIVERSITY (optional)', type: 'FK' },
      { name: 'distance_km', type: '' },
      { name: 'rent_monthly', type: '' },
      { name: 'room_type', type: '' },
      { name: 'furnishing', type: '' },
      { name: 'image_url', type: '' },
      { name: 'latitude', type: '' },
      { name: 'longitude', type: '' },
      { name: 'description', type: '' },
      { name: 'rating', type: '' },
      { name: 'review_count', type: '' },
      { name: 'available_rooms', type: '' },
      { name: 'wifi', type: '' },
      { name: 'food', type: '' },
      { name: 'laundry', type: '' },
      { name: 'security', type: '' },
      { name: 'owner_name', type: '' },
      { name: 'owner_phone', type: '' },
    ],
  },
  {
    name: 'APPLICATION',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'property_id → PROPERTY', type: 'FK' },
      { name: 'tenant_id → USER', type: 'FK' },
      { name: 'status', type: '' },
      { name: 'applicant_phone', type: '' },
      { name: 'message', type: '' },
      { name: 'move_in_date', type: '' },
      { name: 'applied_at', type: '' },
    ],
  },
  {
    name: 'AGREEMENT',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'application_id → APPLICATION (unique, optional)', type: 'FK' },
      { name: 'property_id → PROPERTY', type: 'FK' },
      { name: 'tenant_id → USER', type: 'FK' },
      { name: 'owner_id → USER', type: 'FK' },
      { name: 'start_date', type: '' },
      { name: 'end_date', type: '' },
      { name: 'monthly_rent', type: '' },
      { name: 'status', type: '' },
    ],
  },
  {
    name: 'MESSAGE',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'sender_id → USER', type: 'FK' },
      { name: 'receiver_id → USER', type: 'FK' },
      { name: 'property_id → PROPERTY (optional)', type: 'FK' },
      { name: 'content', type: '' },
      { name: 'sent_at', type: '' },
      { name: 'is_read', type: '' },
    ],
  },
  {
    name: 'NOTIFICATION',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'user_id → USER', type: 'FK' },
      { name: 'title', type: '' },
      { name: 'body', type: '' },
      { name: 'is_read', type: '' },
      { name: 'created_at', type: '' },
    ],
  },
  {
    name: 'SYSTEM_SETTING',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'setting_key', type: 'UK' },
      { name: 'setting_value', type: '' },
      { name: 'description', type: '' },
      { name: 'updated_at', type: '' },
    ],
  },
  {
    name: 'AUDIT_LOG',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'actor_id (no FK)', type: '' },
      { name: 'action', type: '' },
      { name: 'entity_type', type: '' },
      { name: 'entity_id', type: '' },
      { name: 'details', type: '' },
      { name: 'timestamp', type: '' },
      { name: 'ip_address', type: '' },
    ],
  },
  {
    name: 'OTP_VERIFICATION',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'email (no FK)', type: '' },
      { name: 'otp_hash', type: '' },
      { name: 'created_at', type: '' },
      { name: 'expires_at', type: '' },
      { name: 'attempts', type: '' },
      { name: 'used', type: '' },
      { name: 'purpose', type: '' },
    ],
  },
  {
    name: 'PASSWORD_RESET_TOKEN',
    fields: [
      { name: 'id', type: 'PK' },
      { name: 'email (no FK)', type: '' },
      { name: 'token_hash', type: 'UK' },
      { name: 'created_at', type: '' },
      { name: 'expires_at', type: '' },
      { name: 'used', type: '' },
    ],
  },
];

const relationships = [
  'USER 1—N PROPERTY (a manager owns many properties)',
  'PROPERTY 1—N PROPERTY_IMAGE',
  'PROPERTY 1—N PROPERTY_FACILITY',
  'PROPERTY 1—N PROPERTY_CUSTOM_FIELD',
  'UNIVERSITY 1—N STUDENT_ACCOMMODATION (optional university_id)',
  'USER 1—N APPLICATION (tenant_id)',
  'PROPERTY 1—N APPLICATION',
  'APPLICATION 0..1—0..1 AGREEMENT (unique, nullable application_id)',
  'PROPERTY 1—N AGREEMENT',
  'USER 1—N AGREEMENT (tenant_id)',
  'USER 1—N AGREEMENT (owner_id)',
  'USER 1—N MESSAGE (sender_id)',
  'USER 1—N MESSAGE (receiver_id)',
  'PROPERTY 1—N MESSAGE (optional property_id)',
  'USER 1—N NOTIFICATION',
];

export default function ERDiagram() {
  return (
    <div className="min-h-screen bg-white font-sans">
      <Navbar />
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }} className="text-center">
          <h1 className="font-display text-4xl font-bold text-slate-900">Database ER Diagram</h1>
          <p className="text-slate-500 mt-2">Entities, keys and relationships in the WayHome MySQL schema.</p>
          <div className="mt-4 flex items-center justify-center gap-6 text-sm text-slate-600">
            <span className="flex items-center gap-1.5"><Key className="w-4 h-4 text-slate-800" /> Primary key (bold)</span>
            <span className="flex items-center gap-1.5"><LinkIcon className="w-4 h-4 text-blue-600" /> Foreign key</span>
            <span className="flex items-center gap-1.5">UK&nbsp; Unique key</span>
          </div>
        </motion.div>

        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {entities.map((e, i) => (
            <motion.div
              key={e.name}
              initial={{ opacity: 0, y: 16 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: i * 0.05 }}
              className="bg-white rounded-3xl border-2 border-blue-100 shadow-sm overflow-hidden"
            >
              <div className="bg-blue-700 px-5 py-3">
                <h3 className="font-display text-lg font-bold text-white tracking-wide">{e.name}</h3>
              </div>
              <ul className="p-5 space-y-2">
                {e.fields.map((f) => (
                  <li
                    key={f.name}
                    className={`flex items-center gap-2 text-sm font-mono px-3 py-1.5 rounded-lg ${
                      f.type.includes('PK') ? 'bg-slate-100 font-bold text-slate-900' :
                      f.type.includes('FK') ? 'bg-blue-50 text-blue-700' :
                      f.type === 'UK' ? 'bg-amber-50 text-amber-800' : 'text-slate-600'
                    }`}
                  >
                    {f.type.includes('PK') && <Key className="w-4 h-4 shrink-0" />}
                    {f.type.includes('FK') && <LinkIcon className="w-4 h-4 shrink-0" />}
                    <span className="break-all">{f.name}</span>
                    {f.type === 'UK' && <span className="ml-auto text-xs font-sans">UK</span>}
                  </li>
                ))}
              </ul>
            </motion.div>
          ))}
        </div>

        <motion.div
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, delay: 0.2 }}
          className="mt-10 bg-slate-50 border border-slate-200 rounded-3xl p-6 lg:p-8"
        >
          <h2 className="font-display text-2xl font-bold text-slate-900">Relationships</h2>
          <ul className="mt-4 grid sm:grid-cols-2 gap-2.5">
            {relationships.map((r) => (
              <li key={r} className="text-sm text-slate-700 bg-white border border-slate-200 rounded-xl px-4 py-2.5 font-mono">
                {r}
              </li>
            ))}
          </ul>
        </motion.div>
      </main>
      <Footer />
    </div>
  );
}
