import { useEffect, useState } from 'react';
import { useAppStore, autoSuggestions } from './src/lib/store';
import { useAuth } from './src/hooks/useAuth';
import { useCommunity } from './src/hooks/useCommunity';
import { Inventory } from './src/components/Inventory';
import { Recipes } from './src/components/Recipes';
import { Wheel } from './src/components/Wheel';
import { Shopping } from './src/components/Shopping';
import { Settings } from './src/components/Settings';
import { AddItem, type AddPrefill } from './src/components/AddItem';
import { Account } from './src/components/Account';
import { RecipeForm } from './src/components/RecipeForm';
import { Profile } from './src/components/Profile';
import { ReportForm } from './src/components/ReportForm';
import { CookForm } from './src/components/CookForm';
import { Discover } from './src/components/Discover';
import { useGame } from './src/hooks/useGame';
import { Ctx, type AppContext, type ReportRequest } from './src/hooks/ctx';
import type { CommunityRecipe, Recipe } from './src/types';

type Tab = 'envanter' | 'kesfet' | 'tarifler' | 'cark' | 'liste' | 'ayarlar';

export default function App() {
  const auth = useAuth();
  if (!auth.ready || !auth.backend) return <div className="splash">🧺 Mutfak açılıyor…</div>;
  return <Shell auth={auth as typeof auth & { backend: NonNullable<typeof auth.backend> }} />;
}

function Shell({ auth }: { auth: ReturnType<typeof useAuth> & { backend: NonNullable<ReturnType<typeof useAuth>['backend']> } }) {
  const { backend, user } = auth;
  const store = useAppStore(backend, user?.uid ?? null);
  const community = useCommunity(backend, user);
  const [tab, setTab] = useState<Tab>('envanter');
  const [adding, setAdding] = useState<AddPrefill | null>(null);
  const [account, setAccount] = useState(false);
  const [editing, setEditing] = useState<CommunityRecipe | 'yeni' | null>(null);
  const [profileUid, setProfileUid] = useState<string | null>(null);
  const [reporting, setReporting] = useState<ReportRequest | null>(null);
  const [cooking, setCooking] = useState<Recipe | null>(null);
  const [cookVersion, setCookVersion] = useState(0);
  const [moderator, setModerator] = useState(false);
  const game = useGame(backend, community.publicRecipes, cookVersion);
  useEffect(() => { backend.isModerator().then(setModerator).catch(() => setModerator(false)); }, [backend, user]);

  const ctx: AppContext = {
    backend, store, user, community, game, moderator, cookVersion,
    openAccount: () => setAccount(true),
    openProfile: uid => setProfileUid(uid),
    openReport: r => setReporting(r),
    openCook: r => setCooking(r),
  };
  const shopCount = store.state.shopping.filter(s => !s.done).length + autoSuggestions(store.state).length;

  const tabs: { id: Tab; label: string; icon: string; badge?: number }[] = [
    { id: 'envanter', label: 'Mutfak', icon: '🧺' },
    { id: 'kesfet', label: 'Keşfet', icon: '🔥' },
    { id: 'tarifler', label: 'Tarifler', icon: '📖' },
    { id: 'cark', label: 'Çark', icon: '🎡' },
    { id: 'liste', label: 'Liste', icon: '🛒', badge: shopCount },
    { id: 'ayarlar', label: 'Ayarlar', icon: '⚙️' },
  ];
  const current = tabs.find(t => t.id === tab)!;
  const newRecipe = () => (user ? setEditing('yeni') : setAccount(true));

  return (
    <Ctx.Provider value={ctx}>
    <div className="app">
      <header className="top">
        <h1>{current.icon} {current.label}</h1>
        <div className="row">
          {tab === 'envanter' && <button className="btn primary" onClick={() => setAdding({})}>+ Ürün</button>}
          {tab === 'tarifler' && <button className="btn primary" onClick={newRecipe}>+ Tarif</button>}
          <button className="avatar-btn" onClick={() => setAccount(true)} aria-label={user ? 'Hesabım' : 'Giriş yap'}>
            {user ? <span className="avatar">{user.displayName.slice(0, 1).toLocaleUpperCase('tr-TR')}</span> : <span className="btn">Giriş</span>}
          </button>
        </div>
      </header>
      <main>
        {tab === 'envanter' && <Inventory store={store} onAdd={() => setAdding({})} />}
        {tab === 'kesfet' && <Discover onGoRecipes={() => setTab('tarifler')} />}
        {tab === 'tarifler' && <Recipes store={store} community={community} user={user} onNew={newRecipe} onEdit={r => setEditing(r)} onLogin={() => setAccount(true)} />}
        {tab === 'cark' && <Wheel store={store} recipes={community.all} />}
        {tab === 'liste' && <Shopping store={store} onStock={p => setAdding(p)} />}
        {tab === 'ayarlar' && <Settings store={store} user={user} backendKind={backend.kind} onAccount={() => setAccount(true)} moderator={moderator} onModerated={() => setCookVersion(v => v + 1)} />}
      </main>
      <nav className="tabs">
        {tabs.map(t => (
          <button key={t.id} className={tab === t.id ? 'on' : ''} onClick={() => setTab(t.id)}>
            <span className="tab-icon">{t.icon}</span>{t.label}
            {!!t.badge && <span className="tab-badge">{t.badge}</span>}
          </button>
        ))}
      </nav>
      {adding && <div className="overlay" onClick={e => e.target === e.currentTarget && setAdding(null)}><AddItem store={store} prefill={adding} onDone={() => setAdding(null)} /></div>}
      {account && <div className="overlay" onClick={e => e.target === e.currentTarget && setAccount(false)}><Account backend={backend} user={user} sync={store.sync} onClose={() => setAccount(false)} onProfile={() => { setAccount(false); if (user) setProfileUid(user.uid); }} /></div>}
      {editing && <div className="overlay"><RecipeForm initial={editing === 'yeni' ? undefined : editing} maxPhotoPx={backend.maxPhotoPx} onSave={community.save} onClose={() => setEditing(null)} /></div>}
      {profileUid && <div className="overlay" onClick={e => e.target === e.currentTarget && setProfileUid(null)}><Profile uid={profileUid} onClose={() => setProfileUid(null)} /></div>}
      {cooking && <div className="overlay"><CookForm recipe={cooking} onDone={() => setCookVersion(v => v + 1)} onClose={() => setCooking(null)} /></div>}
      {reporting && <div className="overlay" onClick={e => e.target === e.currentTarget && setReporting(null)}><ReportForm req={reporting} onClose={() => setReporting(null)} /></div>}
    </div>
    </Ctx.Provider>
  );
}
