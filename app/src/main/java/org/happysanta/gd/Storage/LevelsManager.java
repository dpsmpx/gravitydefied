package org.happysanta.gd.Storage;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.StatFs;
import org.happysanta.gd.API.API;
import org.happysanta.gd.API.DownloadFile;
import org.happysanta.gd.API.DownloadHandler;
import org.happysanta.gd.API.MrgDownload;
import org.happysanta.gd.API.MrgCatalog;
import org.happysanta.gd.Callback;
import org.happysanta.gd.DoubleCallback;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Global;
import org.happysanta.gd.Levels.LevelHeader;
import org.happysanta.gd.Levels.LevelPackEditor;
import org.happysanta.gd.Levels.Reader;
import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Levels.Loader;
import org.happysanta.gd.Menu.Menu;
import org.happysanta.gd.Menu.MenuScreen;
import org.happysanta.gd.R;
import org.happysanta.gd.Settings;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;

import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.getTimestamp;
import static org.happysanta.gd.Helpers.logDebug;

public class LevelsManager {

	private final GDActivity owner;
	private final android.content.Context storageContext;
	private final LevelsDataSource dataSource;
	private volatile boolean closed;
	private boolean dbOK = false;
	private volatile Level currentLevel;

	public LevelsManager(GDActivity owner) {
		this.owner=java.util.Objects.requireNonNull(owner);
		storageContext=owner.getApplicationContext();
		dataSource = new LevelsDataSource(storageContext);

		try {
			dataSource.open();

			if (!dataSource.isDefaultLevelCreated()) {
				Level level = dataSource.createLevel("GDTR original", "Codebrew Software", 10, 10, 10, 1, 0, 0, true, 1);
				logDebug("LevelsManager: Default level created!");
				logDebug(level);
			}
		} catch (SQLException e) {
			e.printStackTrace();
			logDebug("LevelsManager: db feels bad :(");
			// return;
		}

		logDebug("LevelsManager: db feels OK :)");

		// Shared prefs
		// SharedPreferences settings = getSharedPreferences();
		// long levelId = settings.getLong(PREFS_LEVEL_ID, 0);
		long levelId = Settings.getLevelId();
		if (levelId < 1 || dataSource.getLevel(levelId)==null || !mrgIsAvailable(levelId)) {
			logDebug("LevelsManager: levelId = " + levelId + ", < 1 or mrg is not available; now: reset id");
			/*SharedPreferences.Editor editor = settings.edit();
			editor.putLong(PREFS_LEVEL_ID, 1);
			editor.commit();*/
			resetId();
		}

		reload();
		dbOK = true;
	}

	public void resetId() {
		Settings.setLevelId(1);
	}

	public void reload() {
		long id = Settings.getLevelId();
		currentLevel = dataSource.getLevel(id);

		if (currentLevel == null) {
			logDebug("LevelsManager: failed to load currentLevel; currentId = " + id);
		} else {
			logDebug("LevelsManager: level = " + currentLevel);
		}

	}

	public synchronized void closeDataSource() {
		if(closed)return;
		closed=true;
		dataSource.close();
	}

	private boolean ownerLive(){return !closed&&owner.ownsLiveUi()&&owner.levelsManager==this;}
	private void requireLiveOwner()throws IOException{
		if(!ownerLive())throw new java.io.InterruptedIOException("Pack operation cancelled");
	}
	private String getString(int resource){return owner.getString(resource);}
	private void showAlert(String title,String message,Runnable listener){
		org.happysanta.gd.Helpers.showAlert(owner,this::ownerLive,title,message,listener);
	}

	public long getCurrentId() {
		return currentLevel.getId();
	}

	public synchronized void setCurrentId(long id) {
		if(dataSource.getLevel(id)==null||!mrgIsAvailable(id))throw new IllegalArgumentException("Pack is not available");
		// currentId = id;
		Settings.setLevelId(id);
		/*SharedPreferences settings = getSharedPreferences();
		SharedPreferences.Editor edit = settings.edit();
		edit.putLong(PREFS_LEVEL_ID, id);
		edit.commit();*/
	}

	public Level getCurrentLevel() {
		return currentLevel;
	}

	private static final String DEFAULT_EDITED_MRG_NAME = "default-edited.mrg";

	public File getCurrentLevelsFile() {
		if (currentLevel.getId() > 1)
			return ownedMrgFile(currentLevel.getId());

		File edited = getDefaultEditedLevelsFile();
		return edited.isFile() && edited.canRead() ? edited : null;
	}

	public File getDefaultEditedLevelsFile() {
		return new File(ownedLevelsDirectory(), DEFAULT_EDITED_MRG_NAME);
	}

	private InputStream openEditablePack(Level level)throws IOException{
		if(level==null)throw new IOException("No level pack");
		if(level.getId()==1){
			File edited=getDefaultEditedLevelsFile();
			if(edited.isFile()&&edited.canRead())return new FileInputStream(edited);
			return storageContext.getAssets().open("levels.mrg");
		}
		File file=ownedMrgFile(level.getId());
		if(file==null||!file.isFile()||!file.canRead())throw new IOException("Unable to read level pack");
		return new FileInputStream(file);
	}

	public LevelPackEditor.Pack readPack(Level level)throws Exception{
		return readPack(level,()->true);
	}

	public LevelPackEditor.Pack readPack(Level level,java.util.function.BooleanSupplier current)throws IOException{
		try(InputStream in=openEditablePack(level)){
			return LevelPackEditor.read(in,level.getName(),level.getAuthor(),current);
		}
	}

	public ArrayList<LevelPackEditor.Match> findEditorTracks(Level level,String query,int limit,
	                                                        java.util.function.BooleanSupplier current)throws IOException{
		try(InputStream in=openEditablePack(level)){
			return LevelPackEditor.readMatching(in,query,limit,current);
		}
	}

	/** Read-only byte-for-byte export, including the unmodified bundled original. */
	public InputStream openPackBytes(long id)throws IOException{
		if(id<=0||dataSource.getAnyLevel(id)==null)throw new IOException("Unknown pack");
		File file=id==1?getDefaultEditedLevelsFile():ownedMrgFile(id);
		if(id==1&&!file.isFile())return storageContext.getAssets().open("levels.mrg");
		if(!file.isFile()||!file.canRead())throw new IOException("Pack is not readable");
		return new FileInputStream(file);
	}

	/** Metadata-only change. The bundled original keeps its upstream attribution. */
	public synchronized void renameInstalledPack(long id,PackMetadata labels)throws IOException{
		requireLiveOwner();
		Level stored=dataSource.getLevel(id);
		if(id<=1||stored==null||stored.isDefault())throw new IOException("Pack metadata is read-only");
		if(!dataSource.updatePackLabels(id,labels))throw new IOException("Unable to update pack metadata");
		if(currentLevel!=null&&currentLevel.getId()==id){
			currentLevel.setName(labels.name);currentLevel.setAuthor(labels.author);
		}
	}

	/** Read-only duplicate audit of installed packages; never removes or replaces user data. */
	public Level[] findIdenticalPacks(long id)throws IOException{
		String hash;
		try(InputStream in=openPackBytes(id)){hash=MrgValidator.geometryHash(MrgValidator.readBounded(in));}
		ArrayList<Level> matches=new ArrayList<>();
		for(Level other:getAllInstalledLevels()){
			if(other.getId()==id)continue;
			try(InputStream in=openPackBytes(other.getId())){
				if(hash.equals(MrgValidator.geometryHash(MrgValidator.readBounded(in))))matches.add(other);
			}catch(IOException ignored){}
		}
		return matches.toArray(new Level[0]);
	}

	public synchronized long saveEditedPack(long levelId, LevelPackEditor.Snapshot pack) throws Exception {
		requireLiveOwner();
		if (levelId <= 0) {
			File temp = File.createTempFile("gravitydefied-editor-", ".mrg", storageContext.getCacheDir());
			try {
				try (OutputStream out = new FileOutputStream(temp)) {
					LevelPackEditor.write(pack, out);
				}
				return install(temp, pack.name, pack.author, 0);
			} finally {
				if (temp.exists()) {
					temp.delete();
				}
			}
		}

		if(dataSource.getLevel(levelId)==null)throw new IOException("Pack is not installed");
		File target = levelId == 1 ? getDefaultEditedLevelsFile() : ownedMrgFile(levelId);
		if (target == null) {
			throw new IOException("Unable to save level pack");
		}

		File parent = target.getParentFile();
		if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
			throw new IOException("Unable to create level directory");
		}

		File temp = new File(target.getAbsolutePath() + ".tmp");
		try {
			try (OutputStream out = new FileOutputStream(temp)) {
				LevelPackEditor.write(pack, out);
			}
			// Same-directory rename replaces the target atomically on Android; never delete first.
			if (!temp.renameTo(target)) {
				throw new IOException("Unable to finalize level pack");
			}

			Level stored = dataSource.getLevel(levelId);
			if (stored == null) {
				throw new IOException("Level metadata was not found");
			}
			stored.setName(pack.name);
			stored.setAuthor(pack.author);
			stored.setCount(
					pack.count(0),
					pack.count(1),
					pack.count(2),
					pack.count(3)
			);
			stored.setSize((int) target.length());
			stored.setUnlocked(0, 0, -1, 0);
			stored.setUnlockedLevels(1);
			stored.setUnlockedLeagues(0);
			if (stored.getSelectedLevel() >= LevelPackEditor.GROUPS) {
				stored.setSelectedLevel(0);
			}
			int selectedGroup = stored.getSelectedLevel();
			if (pack.count(selectedGroup)==0) {
				stored.setSelectedLevel(0);
				selectedGroup = 0;
			}
			if (stored.getSelectedTrack() >= pack.count(selectedGroup)) {
				stored.setSelectedTrack(0);
			}
			dataSource.updateLevelMetadata(stored);
			dataSource.updateLevel(stored);
			dataSource.clearHighScores(levelId);
			ReplayStore.deleteForLevel(levelId);

			if (currentLevel != null && currentLevel.getId() == levelId) {
				currentLevel = stored;
			}
			return levelId;
		} finally {
			if (temp.exists()) {
				temp.delete();
			}
		}
	}

	private boolean mrgIsAvailable(long id) {
		if (id == 1) // This is default built-in levels.mrg
			return true;

		File file = ownedMrgFile(id);
		return file != null && file.isFile() && file.canRead();
	}

	public boolean isDbOK() {
		return dbOK;
	}

	public synchronized long install(File file, String name, String author, long apiId) throws Exception {
		requireLiveOwner();
		if (file == null || !file.isFile() || !file.canRead()) {
			throw new IOException("Unable to read " + (file == null ? "level file" : file.getAbsolutePath()));
		}
		if (!ownedSpaceAvailable(file.length())) {
			throw new Exception(getString(R.string.e_no_space_left));
		}

		LevelHeader header;
		try (InputStream inputStream = new FileInputStream(file)) {
			header = MrgValidator.validate(MrgValidator.readBounded(inputStream));
		}
		Level level = dataSource.createLevel(
				name,
				author,
				header.getCount(0),
				header.getCount(1),
				header.getCount(2),
				header.getCount(3),
				0,
				getTimestamp(),
				false,
				apiId
		);
		long id = level.getId();
		if (id < 1) {
			throw new Exception(getString(R.string.e_cannot_save_level));
		}

		File newFile = ownedMrgFile(id);
		try {
			copy(file, newFile);
		} catch (Exception e) {
			dataSource.deleteLevel(level);
			if (newFile != null && newFile.exists()) {
				newFile.delete();
			}
			throw e;
		}
		return id;
	}

	public long install(Uri uri, String name, String author, long apiId) throws Exception {
		requireLiveOwner();
		if (uri == null) {
			throw new IOException("No level file selected");
		}

		File temp = File.createTempFile("gravitydefied-import-", ".mrg", storageContext.getCacheDir());
		try {
			InputStream input = storageContext.getContentResolver().openInputStream(uri);
			if (input == null) {
				throw new IOException("Unable to open selected file");
			}
			try (InputStream in = input; OutputStream out = new FileOutputStream(temp)) {
				MrgValidator.copyBounded(in,out);
			}
			return install(temp, name, author, apiId);
		} finally {
			if (temp.exists()) {
				temp.delete();
			}
		}
	}

	public void installAsync(Uri uri, String name, String author, long apiId, final DoubleCallback callback) {
		if(!ownerLive())return;
		GDActivity gd = owner;
		final ProgressDialog progressDialog = ProgressDialog.show(gd, getString(R.string.install), getString(R.string.installing), true);

		new AsyncInstallLevel() {
			@Override
			protected void onPostExecute(Object result) {
				if(!ownerLive())return;
				progressDialog.dismiss();

				if (result instanceof Throwable) {
					Throwable throwable = (Throwable) result;
					throwable.printStackTrace();
					showAlert(getString(R.string.error), throwable.getMessage(), null);
					if (callback != null)
						callback.onFail();
					return;
				}

				if (callback != null)
					callback.onDone((long) result);
			}
		}.execute(uri, name, author, apiId);
	}

	public void installAsync(File file, String name, String author, long apiId, final DoubleCallback callback) {
		installFileAsync(file,name,author,apiId,callback,false);
	}
	private void installFileAsync(File file,String name,String author,long apiId,DoubleCallback callback,boolean deleteSource){
		if(!ownerLive()){if(deleteSource)file.delete();return;}
		GDActivity gd = owner;
		final ProgressDialog progressDialog = ProgressDialog.show(gd, getString(R.string.install), getString(R.string.installing), true);

		new AsyncInstallLevel() {
			@Override
			protected void onPostExecute(Object result) {
				if(deleteSource)file.delete();
				if(!ownerLive())return;
				progressDialog.dismiss();

				if (result instanceof Throwable) {
					Throwable throwable = (Throwable) result;
					throwable.printStackTrace();
					showAlert(getString(R.string.error), throwable.getMessage(), null);
					if (callback != null)
						callback.onFail();
					return;
				}

				if (callback != null)
					callback.onDone((long) result);
			}
		}.execute(file, name, author, apiId);
	}

	/** A complete candidate is prepared before the live pack identity is changed. */
	public static final class PreparedPack{
		public final Level level;
		public final Loader loader;
		private final Level previous;
		private PreparedPack(Level previous,Level level,Loader loader){
			this.previous=previous;this.level=level;this.loader=loader;
		}
	}
	public void load(Level level) throws RuntimeException {
		if(level==null)return;
		GDActivity gd=owner;
		long id=level.getId();
		gd.runOnUiThread(()->switchPackAsync(gd,id,null,success->{
			if(!success)showAlert(getString(R.string.error),getString(R.string.catalog_selection_failed),null);
		}));
	}
	public void switchPackAsync(GDActivity gd,long id,org.happysanta.gd.Game.TrackCatalog.Entry entry,
			java.util.function.Consumer<Boolean> completion){
		if(gd!=owner||!ownerLive()||gd.menu==null){completion.accept(false);return;}
		gd.menu.requestPackSwitch(gd,id,entry,completion);
	}

	/** Game-menu worker only. Validate target, exact catalog identity and selected geometry. */
	public synchronized PreparedPack prepareLivePack(long id,org.happysanta.gd.Game.TrackCatalog.Entry entry)throws Exception{
		Level previous=currentLevel;
		Level target=dataSource.getLevel(id);
		if(target==null||!mrgIsAvailable(id))throw new IOException("Pack is not available");
		File file=id==1?getDefaultEditedLevelsFile():ownedMrgFile(id);
		if(id==1&&!file.isFile())file=null;
		Loader candidate=new Loader(file,storageContext.getAssets()::open);
		int group=target.getSelectedLevel(),track=target.getSelectedTrack();
		if(entry!=null){
			group=entry.group;track=entry.track;
			if(entry.packId!=id||entry.geometry==null||group<0||group>=4||track<0||
					group>target.getUnlockedLevels()||track>target.getUnlocked(group))
				throw new IOException("Track is not unlocked");
			try(InputStream in=openPackBytes(id)){
				if(!MrgValidator.matchesTrack(MrgValidator.readBounded(in),group,track,entry.name,entry.geometry))
					throw new IOException("Track changed");
			}
		}else{
			if(group<0||group>=candidate.names.length||candidate.names[group]==null||candidate.names[group].length==0)
				group=0;
			if(track<0||track>=candidate.names[group].length)track=0;
		}
		if(group<0||group>=candidate.names.length||candidate.names[group]==null||
				track<0||track>=candidate.names[group].length)
			throw new IOException("Invalid selected track");
		if(!candidate.commitSelection(candidate.prepareSelection(group,track)))
			throw new IOException("Unable to prepare pack");
		target.setSelectedLevel(group);target.setSelectedTrack(track);
		target.setSelectedLeague(Math.max(0,Math.min(target.getSelectedLeague(),Math.min(3,Math.max(0,target.getUnlockedLeagues())))));
		// Only the target's selected coordinates are written, never its progression.
		if(entry!=null&&!dataSource.selectTrack(id,group,track))throw new IOException("Unable to select track");
		return new PreparedPack(previous,target,candidate);
	}

	/** UI publication after preparation, with no file or database reads. */
	public synchronized boolean activatePreparedPack(PreparedPack prepared){
		if(prepared==null||currentLevel!=prepared.previous)return false;
		Settings.setLevelId(prepared.level.getId());
		currentLevel=prepared.level;
		return true;
	}

	public boolean isApiIdInstalled(long apiId) {
		return dataSource.isApiIdInstalled(apiId);
	}

	public Level[] getInstalledLevels(int offset, int count) {
		return dataSource.getLevels(offset, count).toArray(new Level[0]);
	}

	public Level getLeveL(long id) {
		return dataSource.getLevel(id);
	}

	public Level[] getAllInstalledLevels() {
		return dataSource.getAllLevels().toArray(new Level[0]);
	}

	public synchronized HashMap<String, Double> getLevelsStat() {
		Level[] levels = getAllInstalledLevels();
		HashMap<String, Double> stat = new HashMap<>();
		if (levels.length > 0) {
			for (Level level : levels) {
				int[] completed = level.getUnlockedAll();
				int completedCount = 0;
				for (int i = 0; i < completed.length; i++) {
					if (completed[i] < 0) completed[i] = 0;
					completedCount += completed[i];
				}

				double totalCount = level.getCountEasy() + level.getCountMedium() + level.getCountHard() + level.getCountEndless();
				double per = completedCount / totalCount * 100;

				stat.put(String.valueOf(level.getApiId()), per);
			}
		}
		return stat;
	}

	/** Soft deletion retains original identity and all files; archived packs cannot be loaded. */
	public synchronized void archivePack(long id)throws IOException{
		requireLiveOwner();
		if(id<=1||id==Settings.getLevelId()||currentLevel!=null&&id==currentLevel.getId())
			throw new IOException(getString(R.string.pack_archive_protected));
		if(!mrgIsAvailable(id)||!dataSource.setArchived(id,true))
			throw new IOException(getString(R.string.pack_archive_failed));
	}
	public synchronized void restoreArchivedPack(long id)throws IOException{
		requireLiveOwner();
		if(id<=1||!mrgIsAvailable(id)||!dataSource.setArchived(id,false))
			throw new IOException(getString(R.string.pack_restore_failed));
	}
	public Level[] getArchivedPacks(){
		return dataSource.getArchivedLevels().toArray(new Level[0]);
	}
	public boolean isArchived(long id){return dataSource.isArchived(id);}

	public void archiveAsync(Level level,final Runnable callback){
		if(!ownerLive())return;
		GDActivity gd=owner;
		final ProgressDialog progress=ProgressDialog.show(gd,getString(R.string.pack_archive),getString(R.string.pack_archive_working),true,false);
		final long id=level.getId();
		new AsyncTask<Void,Void,Exception>(){
			@Override protected Exception doInBackground(Void... unused){
				try{archivePack(id);return null;}catch(Exception e){return e;}
			}
			@Override protected void onPostExecute(Exception error){
				if(!ownerLive())return;
				progress.dismiss();
				if(error!=null){showAlert(getString(R.string.error),error.getMessage(),null);return;}
				if(callback!=null)callback.run();
			}
		}.execute();
	}

	public void updateLevelSettings() {
		dataSource.updateLevel(currentLevel);
	}

	/** Write only the captured old Activity's active pack, after its worker stops. */
	public synchronized void persistShutdownProgress(Level expected,Level snapshot){
		if(expected==null||expected!=currentLevel||snapshot==null||snapshot.getId()<=0||
				snapshot.getId()!=expected.getId())throw new IllegalStateException("Stale shutdown progress");
		dataSource.updateFinishProgress(snapshot);
	}

	/** A captured finish must never update a replaced or different active pack. */
	public synchronized HighScores persistClassicFinish(Level expected,Level snapshot,HighScores displayed,
			int league,String name,long time){
		if(expected==null||expected!=currentLevel||snapshot==null||snapshot.getId()<=0||
				snapshot.getId()!=expected.getId()||displayed==null||displayed.getLevelId()!=snapshot.getId())
			throw new IllegalStateException("Stale finish progress");
		return dataSource.commitClassicFinish(snapshot,displayed,league,name,time);
	}

	/** Read-only content comparison, not name or source-ID comparison. */
	private long installedGeometry(MrgCatalog.Pack pack,java.util.function.BooleanSupplier current)throws IOException{
		for(Level[] set:new Level[][]{getAllInstalledLevels(),getArchivedPacks()}){
			for(Level level:set){
				if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Cancelled");
				try(InputStream in=openPackBytes(level.getId())){
					if(MrgValidator.matchesPackGeometry(MrgValidator.readBounded(in,current),pack.files.get(0).counts,pack.geometry,current))return level.getId();
				}catch(java.io.InterruptedIOException cancelled){throw cancelled;}
				catch(IOException ignored){}
			}
		}
		if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Cancelled");
		return 0;
	}
	private synchronized long installCatalogFile(File file,MrgCatalog.Pack pack,MrgCatalog.FileRef source)throws Exception{
		requireLiveOwner();
		long found=installedGeometry(pack,()->ownerLive());
		if(found>0)return -found;
		return install(file,source.name,source.author,pack.originalApiId());
	}
	/** Serialized with edits/install/archive. One fresh duplicate scan, then decode
	 * only the selected asset. A second scan is unnecessary inside this transaction. */
	private synchronized long installBundledCatalog(MrgCatalog.Pack pack,java.util.function.BooleanSupplier current)throws Exception{
		requireLiveOwner();
		long found=installedGeometry(pack,current);
		if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Cancelled");
		if(found>0)return -found;
		byte[] bytes;
		try(InputStream in=storageContext.getAssets().open(pack.bundledAsset())){
			bytes=MrgValidator.readBounded(in,current);
		}
		MrgCatalog.FileRef verified=pack.verifyBundled(bytes);
		if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Cancelled");
		File temp=File.createTempFile("bundled-mrg-", ".mrg",storageContext.getCacheDir());
		try{
			try(FileOutputStream out=new FileOutputStream(temp)){out.write(bytes);}
			if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Cancelled");
			return install(temp,verified.name,verified.author,pack.originalApiId());
		}finally{temp.delete();}
	}
	public void downloadVerifiedCatalog(MrgCatalog.Pack pack,MrgCatalog.FileRef source){
		installVerifiedCatalog(pack,source,false);
	}
	public void openBundledCatalog(MrgCatalog.Pack pack){
		installVerifiedCatalog(pack,pack.files.get(0),true);
	}
	private void installVerifiedCatalog(MrgCatalog.Pack pack,MrgCatalog.FileRef source,boolean bundled){
		final GDActivity gd=owner;
		gd.runOnUiThread(()->{
			if(!ownerLive())return;
			ProgressDialog progress=new ProgressDialog(gd);
			progress.setMessage(gd.getString(bundled?R.string.installing:R.string.downloading));
			progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
			progress.setMax(100);progress.setIndeterminate(true);
			java.util.concurrent.atomic.AtomicBoolean cancelled=new java.util.concurrent.atomic.AtomicBoolean(false);
			progress.setCancelable(true);progress.setOnCancelListener(d->cancelled.set(true));progress.show();
			new Thread(()->{
				File temp=null;long result=0;Throwable failure=null;
				try{
					requireLiveOwner();
					if(bundled)result=installBundledCatalog(pack,()->!cancelled.get()&&ownerLive());
					else{
					long found=installedGeometry(pack,()->!cancelled.get()&&ownerLive());
					if(found>0)result=-found;
					else{
						if(cancelled.get()||!ownerLive())throw new java.io.InterruptedIOException("Cancelled");
						byte[] bytes=MrgDownload.fetchVerified(source,u->(java.net.HttpURLConnection)u.openConnection(),
							p->gd.runOnUiThread(()->{if(ownerLive()&&!cancelled.get()&&progress.isShowing()){progress.setIndeterminate(false);progress.setProgress(p);}}),()->cancelled.get()||!ownerLive());
						if(cancelled.get()||!ownerLive())throw new java.io.InterruptedIOException("Cancelled");
						temp=File.createTempFile("verified-mrg-", ".mrg",gd.getCacheDir());
						try(FileOutputStream out=new FileOutputStream(temp)){out.write(bytes);}
						if(cancelled.get()||!ownerLive())throw new java.io.InterruptedIOException("Cancelled");
						gd.runOnUiThread(()->{if(ownerLive()&&progress.isShowing()){progress.setCancelable(false);progress.setMessage(gd.getString(R.string.installing));}});
						result=installCatalogFile(temp,pack,source);
					}
					}
				}catch(Exception e){failure=e;}
				finally{if(temp!=null)temp.delete();}
				final long installed=result;final Throwable error=failure;
				gd.runOnUiThread(()->{
					if(!ownerLive())return;
					progress.dismiss();
					if(cancelled.get()&&installed==0)return;
					// Cancellation may race a committed install; retain the data but
					// do not automatically navigate after the user dismissed the dialog.
					if(bundled&&cancelled.get())return;
					if(error!=null)showAlert(getString(R.string.error),gd.getString(R.string.mrg_download_error,String.valueOf(error.getMessage())),null);
					else if(installed<0&&isArchived(-installed))showAlert(getString(R.string.installed),getString(R.string.pack_duplicate_archived),null);
					else if(bundled&&installed!=0){
						long id=Math.abs(installed);
						if(id!=getCurrentId())switchPackAsync(gd,id,null,ok->{
							if(!ok&&ownerLive())showAlert(getString(R.string.error),getString(R.string.catalog_selection_failed),null);
						});
					}else if(installed<0)showAlert(getString(R.string.installed),getString(R.string.mrg_catalog_duplicate_installed),null);
					else if(installed>0)showSuccessfullyInstalledDialog();
				});
			},"VerifiedMrgInstall").start();
		});
	}

	public void downloadLevel(final Level level, final Callback successCallback) {
		if(!ownerLive())return;
		// The legacy catalog has only an original API ID, not a geometry hash.
		if(level.getApiId()>0)for(Level archived:getArchivedPacks()){
			if(archived.getApiId()==level.getApiId()){
				showAlert(getString(R.string.pack_archive_list),getString(R.string.pack_duplicate_archived),null);
				return;
			}
		}
		downloadLevelFrom(level,successCallback,null);
	}
	private void downloadLevelFrom(final Level level,final Callback successCallback,final MrgDownload.Expected mirror){
		if(!ownerLive())return;
		final GDActivity gd = owner;
		File outputDir = gd.getCacheDir();

		try {
			boolean readable = ownedLevelsDirectory().canRead();
			if (!readable) {
				throw new Exception(getString(R.string.e_external_storage_is_not_readable));
			}

			if (!org.happysanta.gd.Helpers.isOnline(storageContext)) {
				throw new Exception(getString(R.string.e_no_network_connection));
			}

			if (!ownedSpaceAvailable(level.getSize())) {
				throw new Exception(getString(R.string.e_no_space_left));
			}

			final File outputFile = File.createTempFile("levels" + level.getApiId(), "mrg", outputDir);
			FileOutputStream out = new FileOutputStream(outputFile);

			// logDebug("downloadLevel: 4");
			// final API api = new API();
			final ProgressDialog progress;
			final DownloadFile downloadFile = new DownloadFile(mirror==null?API.getMrgURL(level.getApiId()):mirror.url(), out, mirror);

			progress = new ProgressDialog(gd);
			progress.setMessage(getString(R.string.downloading));
			progress.setIndeterminate(true);
			progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
			progress.setCancelable(true);

			final DownloadHandler handler = new DownloadHandler() {
				@Override
				public void onFinish(Throwable error) {
					if(!ownerLive()){outputFile.delete();return;}
					progress.dismiss();

					if (error != null) {
						outputFile.delete();
						if(error instanceof java.io.InterruptedIOException && "Cancelled".equals(error.getMessage()))return;
						showDownloadFallback(level,successCallback,mirror,error);
						return;
					}

					// Install
					installFileAsync(outputFile, level.getName(), level.getAuthor(), level.getApiId(), new DoubleCallback() {
						@Override
						public void onDone(Object... objects) {
							long id = (long) objects[0];
							outputFile.delete();

							if (successCallback != null)
								successCallback.onDone(id);
						}

						@Override
						public void onFail() {
							outputFile.delete();
						}
					},true);
				}

				@Override
				public void onStart() {
					if(ownerLive())progress.show();
				}

				@Override
				public void onProgress(int pr) {
					if(!ownerLive())return;
					progress.setIndeterminate(false);
					progress.setMax(100);
					progress.setProgress(pr);
				}
			};
			progress.setOnCancelListener(new DialogInterface.OnCancelListener() {
				@Override
				public void onCancel(DialogInterface dialog) {
					downloadFile.cancel();
				}
			});

			downloadFile.setOwnerCancelled(()->!ownerLive());
			downloadFile.setDownloadHandler(handler);
			downloadFile.start();
		} catch (Exception e) {
			showAlert(getString(R.string.error), e.getMessage(), null);
		}
	}

	private void showDownloadFallback(Level level,Callback callback,MrgDownload.Expected attempted,Throwable error){
		GDActivity gd=owner;
		if(!ownerLive())return;
		MrgDownload.Expected candidate=null;
		if(attempted==null)try{
			candidate=MrgDownload.lookup(gd.getAssets().open("mrg-mirror-index.tsv"),level.getApiId());
			// A stale mirror entry must not silently replace a differently sized catalog pack.
			if(candidate!=null&&level.getSize()>0&&candidate.size!=level.getSize())candidate=null;
		}catch(Exception ignored){}
		final MrgDownload.Expected fallback=candidate;
		AlertDialog.Builder dialog=new AlertDialog.Builder(gd)
				.setTitle(R.string.error)
				.setMessage(gd.getString(R.string.mrg_download_error,String.valueOf(error.getMessage()))+
						(fallback==null?"":"\n\n"+gd.getString(R.string.mrg_mirror_notice)))
				.setNegativeButton(android.R.string.cancel,null)
				.setNeutralButton(R.string.mrg_manual_source,(d,w)->{
					if(!ownerLive())return;
					try{gd.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
							Uri.parse("https://gdmod.ru/tracks/")));}
					catch(Exception e){showAlert(getString(R.string.error),getString(R.string.mrg_manual_hint),null);}
				});
		if(fallback!=null)dialog.setPositiveButton(R.string.mrg_mirror_retry,(d,w)->{if(ownerLive())downloadLevelFrom(level,callback,fallback);});
		else dialog.setPositiveButton(R.string.install_mrg,(d,w)->{if(ownerLive())gd.openMrgFilePicker();});
		dialog.show();
	}

	public void showSuccessfullyInstalledDialog() {
		if(!ownerLive())return;
		GDActivity gd = owner;
		AlertDialog success = new AlertDialog.Builder(gd)
				.setTitle(getString(R.string.installed))
				.setMessage(getString(R.string.successfully_installed))
				.setPositiveButton(getString(R.string.ok), null)
				.setNegativeButton(getString(R.string.open_installed), new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if(!ownerLive()||gd.menu==null)return;
						Menu menu = gd.menu;
						MenuScreen currentMenu = menu.getCurrentMenu(),
								newMenu = menu.managerInstalledScreen;

						if(currentMenu==null)return;
						if (currentMenu == menu.managerDownloadScreen || currentMenu.getNavTarget() == menu.managerDownloadScreen) {
							menu.managerDownloadScreen.onHide(menu.managerScreen);
						}

						menu.setCurrentMenu(newMenu, false);
					}
				})
				.create();
		success.show();
	}

	public HashMap<Long, Long> findInstalledLevels(ArrayList<Long> apiIds) {
		return dataSource.findInstalledLevels(apiIds);
	}

	public HighScores getHighScores(int level, int track) {
		return getHighScoresForPack(currentLevel.getId(),level,track);
	}

	/** Read a captured pack, not whichever pack happens to be active when the worker runs. */
	public HighScores getHighScoresForPack(long packId,int level,int track){
		return dataSource.getHighScores(packId,level,track);
	}

	public HighScores getHighScoresForPack(long packId,int level,int track,int multiplier){
		return dataSource.getHighScores(packId,level,track,multiplier);
	}
	public HighScores recordHighScore(HighScores displayed,int league,String name,long time) {
		return dataSource.recordHighScore(displayed.getLevelId(),displayed.getLevel(),
			(int)displayed.getTrack(),league,name,time,displayed.getSimulationMultiplier());
	}

	public synchronized void clearHighScoresForPack(long packId) {
		// Zero is the legacy all-packs sentinel. Never allow it through the scoped path.
		if(packId<=0||currentLevel==null||currentLevel.getId()!=packId)
			throw new IllegalArgumentException("Invalid or stale pack");
		dataSource.clearHighScores(packId);
	}

	public void clearAllHighScores() {
		dataSource.clearHighScores(0);
	}

	/** Idempotent storage reset. Call only while gameplay and old menu saves are blocked.
	 * The marker spans SQLite, files and preferences, which cannot share a transaction. */
	public synchronized void completeFullReset()throws IOException{
		Settings.setFullResetPending(true);
		File edited=getDefaultEditedLevelsFile();
		if(edited.exists()&&!edited.delete())throw new IOException("Unable to remove edited original");
		ReplayStore.deleteForLevelChecked(1);
		dataSource.resetClassicProgress();
		Settings.finishFullReset();
	}

	/** Retain the selected installed pack when valid; otherwise use bundled original. */
	public synchronized PreparedPack prepareResetPack()throws Exception{
		long selected=getCurrentId();
		completeFullReset();
		try{return prepareLivePack(selected,null);}
		catch(Exception ex){
			if(selected==1)throw ex;
			return prepareLivePack(1,null);
		}
	}

	private static final String LEVELS_DIRECTORY_NAME = "GDLevels";

	public static boolean isExternalStorageWritable() {
		return getLevelsDirectory().canWrite();
	}

	public static boolean isExternalStorageReadable() {
		return getLevelsDirectory().canRead();
	}

	public static File getLevelsDirectory() {
		return levelsDirectory(getGDActivity());
	}
	private File ownedLevelsDirectory(){return levelsDirectory(storageContext);}
	private File ownedMrgFile(long id){return id==1?null:new File(ownedLevelsDirectory(),id+".mrg");}
	private boolean ownedSpaceAvailable(long bytes){return bytes<=0||new StatFs(ownedLevelsDirectory().getPath()).getAvailableBytes()>=bytes;}
	private static File levelsDirectory(android.content.Context activity){
		File base = activity.getExternalFilesDir(null);
		if (base == null) {
			base = activity.getFilesDir();
		}
		File file = new File(base, LEVELS_DIRECTORY_NAME);
		if (!file.exists() && !file.mkdirs() && !file.isDirectory()) {
			logDebug("LevelsManager.getLevelsDirectory: directory not created");
		}
		return file;
	}

	public static String getMrgFileNameById(long id) {
		return new File(getLevelsDirectory(), id + ".mrg").getAbsolutePath();
	}

	public static File getMrgFileById(long id) {
		if (id == 1) return null;
		return new File(getMrgFileNameById(id));
	}

	public static void copy(File src, File dst) throws IOException {
		try (InputStream in = new FileInputStream(src)) {
			copy(in, dst);
		}
	}

	private static void copy(InputStream in, File dst) throws IOException {
		if (dst == null) {
			throw new IOException("Invalid destination");
		}
		File parent = dst.getParentFile();
		if (parent != null && !parent.exists() && !parent.mkdirs()) {
			throw new IOException("Unable to create destination directory");
		}
		try (OutputStream out = new FileOutputStream(dst)) {
			byte[] buf = new byte[8192];
			int len;
			while ((len = in.read(buf)) != -1) {
				out.write(buf, 0, len);
			}
		}
	}

	public static boolean isSpaceAvailable(long bytes) {
		if (bytes <= 0) {
			return true;
		}
		StatFs stat = new StatFs(getLevelsDirectory().getPath());
		return stat.getAvailableBytes() >= bytes;
	}

	private class AsyncInstallLevel extends AsyncTask<Object, Void, Object> {
		@Override
		protected Object doInBackground(Object... objects) {
			Object source = objects[0];
			String name = (String) objects[1];
			String author = (String) objects[2];
			long apiId = (long) objects[3];

			try {
				if (source instanceof File) {
					return install((File) source, name, author, apiId);
				}
				if (source instanceof Uri) {
					return install((Uri) source, name, author, apiId);
				}
				return new IOException("Unsupported level file source");
			} catch (Throwable e) {
				return e;
			}
		}
	}

}
