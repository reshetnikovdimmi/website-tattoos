package ru.tattoo.maxsim.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.repository.ContactInfoRepository;
import ru.tattoo.maxsim.service.interf.ContactInfoService;
import ru.tattoo.maxsim.storage.ImageStorage;

@Service
public class ContactInfoServiceImpl extends AbstractCRUDService<ContactInfo, Long> implements ContactInfoService {

  @Autowired
  private ContactInfoRepository contactInfoRepository;

  @Autowired
  private ImageStorage imageStorage;

  @Override
  protected ImageStorage getImageStorage() {
    return imageStorage;
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public void create(ContactInfo entity) {
    super.create(entity);
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public ContactInfo update(ContactInfo entity) {
    return super.update(entity);
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public void delete(ContactInfo entity) {
    super.delete(entity);
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public void deleteById(Long id) throws IOException {
    super.deleteById(id);
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public void deleteAll() {
    super.deleteAll();
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public List<ContactInfo> saveAll(List<ContactInfo> entities) {
    return super.saveAll(entities);
  }

  @Override
  @CacheEvict(cacheNames = "siteChrome", allEntries = true)
  public ContactInfo saveImg(MultipartFile fileImport, ContactInfo entity) throws IOException {
    return super.saveImg(fileImport, entity);
  }

  @Override
  protected String getImageFileName(ContactInfo entity) {
    return null;
  }

  @Override
  protected void setImageFileName(ContactInfo entity, String fileName) {

  }

  @Override
  void prepareObject(ContactInfo entity, String fileName) {
    setImageFileName(entity, fileName);
  }

  @Override
  CrudRepository<ContactInfo, Long> getRepository() {
    return contactInfoRepository;
  }
}